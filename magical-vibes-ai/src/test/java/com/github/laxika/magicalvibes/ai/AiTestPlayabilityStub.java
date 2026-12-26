package com.github.laxika.magicalvibes.ai;

import com.github.laxika.magicalvibes.service.spell.CostCandidates;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.Takes;
import com.github.laxika.magicalvibes.model.CostAction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaCost;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.ManaSpendContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DiscardXCardsCost;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.service.GameActionAvailabilityService;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastOption;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.spell.CastCosts;
import org.mockito.Mockito;

import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;

/**
 * Installs realistic answers for the two engine queries behind the AI's engine-backed
 * castability check ({@code isSpellCastable}), so the mock-wired AI unit tests stay meaningful
 * without pulling in the full engine stack (harness-based tests use the real engine):
 * <ul>
 *   <li>{@link GameActionAvailabilityService#legalHandCasts} — derived from the hand and the
 *       {@code isCardPlayable} answer ({@link #installLegalHandCasts}).</li>
 *   <li>{@link GameActionAvailabilityService#isCardPlayable} — plain affordability against the passed pool
 *       plus the test's stubbed cast-cost modifier, and the creature-mana requirement; and
 *       {@link GameActionAvailabilityService#isCardPlayableFrom}, the same answer for a named zone.</li>
 *   <li>{@link CastingCostService#canPayAdditionalSpellCosts} — non-mana additional-cost
 *       satisfiability (sacrifice / graveyard-exile) computed from the board, mirroring the real
 *       engine query so tests that stage an unpayable sacrifice cost still see the AI decline.</li>
 *   <li>{@link CastingCostService#additionalCostParts} — the parts of the card's own additional costs, so the AI
 *       keys the objects it names for them.</li>
 *   <li>{@link CastingCostService#costCandidates} — for each of those parts that takes permanents, the caster's
 *       permanents of the kind its cost consumes; for a discard, the caster's other hand cards; for a graveyard
 *       exile, their graveyard cards of its type ({@link #costCandidates}).</li>
 * </ul>
 */
final class AiTestPlayabilityStub {

    private AiTestPlayabilityStub() {
    }

    static void install(GameActionAvailabilityService actionAvailabilityService, CastingCostService castingCostService,
                        GameQueryService gameQueryService) {
        installPotentialManaService(actionAvailabilityService, gameQueryService);

        Mockito.lenient().when(castingCostService.canPayAdditionalSpellCosts(
                        any(GameData.class), any(UUID.class), any(Card.class), any(), any()))
                .thenAnswer(inv -> {
                    GameData gameData = inv.getArgument(0);
                    UUID playerId = inv.getArgument(1);
                    Card card = inv.getArgument(2);
                    return canPayAdditionalSpellCosts(gameData, playerId, card);
                });
        // The parts of a card's own additional costs, as the engine lists them for a card with no costs granted by the
        // battlefield, so the AI keys the objects it names to them.
        Mockito.lenient().when(castingCostService.additionalCostParts(
                        any(GameData.class), any(UUID.class), any(Card.class)))
                .thenAnswer(inv -> {
                    Card card = inv.getArgument(2);
                    return CastCosts.additionalCostParts(
                            new AdditionalSpellCostService(null, null,
                                    (com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry) null)
                                    .peek(card).extractedCosts(), card);
                });
        Mockito.lenient().when(castingCostService.costCandidates(any(GameData.class), any(UUID.class), any(UUID.class),
                        any(CastCosts.CastChoices.class), anyInt()))
                .thenAnswer(inv -> costCandidates(castingCostService, gameQueryService, inv.getArgument(0),
                        inv.getArgument(1), inv.getArgument(2), inv.getArgument(4)));
        // Mirror of the card-level discard-cost query: null = no discard cost on the card,
        // else the indices of every other hand card (predicate treated as satisfiable).
        Mockito.lenient().when(castingCostService.validDiscardCostIndices(
                        any(GameData.class), any(UUID.class), any(Card.class)))
                .thenAnswer(inv -> {
                    GameData gameData = inv.getArgument(0);
                    UUID playerId = inv.getArgument(1);
                    Card card = inv.getArgument(2);
                    boolean hasDiscardCost = card.getCastingCosts().stream()
                            .anyMatch(e -> e instanceof DiscardCardTypeCost
                                    || e instanceof AnyOfCost anyOf && isDiscardOrMana(anyOf));
                    if (!hasDiscardCost) {
                        return null;
                    }
                    List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
                    List<Integer> indices = new java.util.ArrayList<>();
                    for (int i = 0; i < hand.size(); i++) {
                        if (!hand.get(i).getId().equals(card.getId())) {
                            indices.add(i);
                        }
                    }
                    return indices;
                });
        Mockito.lenient().when(castingCostService.applyColoredManaCostReductions(
                        any(GameData.class), any(UUID.class), any(Card.class), any(ManaCost.class)))
                .thenAnswer(inv -> inv.getArgument(3));
        Mockito.lenient().when(actionAvailabilityService.isCardPlayable(
                        any(GameData.class), any(UUID.class), any(Card.class), any(ManaPool.class), anyInt()))
                .thenAnswer(inv -> {
                    GameData gameData = inv.getArgument(0);
                    UUID playerId = inv.getArgument(1);
                    Card card = inv.getArgument(2);
                    ManaPool pool = inv.getArgument(3);
                    int additionalGenericCost = inv.getArgument(4);
                    ManaCost cost = castingCostService.applyColoredManaCostReductions(
                            gameData, playerId, card, new ManaCost(card.getManaCost()));
                    int modifier = castingCostService.getCastCostModifier(gameData, playerId, card)
                            + additionalGenericCost;
                    if (!cost.canPay(pool, modifier)) {
                        return false;
                    }
                    return !card.isRequiresCreatureMana() || cost.canPayCreatureOnly(pool, ManaSpendContext.NONE, modifier);
                });
        // These suites stage no other face, so the front face is castable when the card is playable.
        Mockito.lenient().when(actionAvailabilityService.isFrontFaceCastable(
                        any(GameData.class), any(UUID.class), any(Card.class), any(ManaPool.class), anyInt()))
                .thenAnswer(inv -> actionAvailabilityService.isCardPlayable(inv.getArgument(0), inv.getArgument(1),
                        inv.getArgument(2), inv.getArgument(3), inv.getArgument(4)));
        // The same answer for a card judged from a named hand or the command zone.
        Mockito.lenient().when(actionAvailabilityService.isFrontFaceCastableFrom(any(GameData.class), any(UUID.class),
                        any(Card.class), any(com.github.laxika.magicalvibes.model.Zone.class), any(UUID.class),
                        any(ManaPool.class), anyInt()))
                .thenAnswer(inv -> actionAvailabilityService.isCardPlayable(inv.getArgument(0), inv.getArgument(1),
                        inv.getArgument(2), inv.getArgument(5), inv.getArgument(6)));
        Mockito.lenient().when(actionAvailabilityService.isCardPlayableFrom(any(GameData.class), any(UUID.class),
                        any(Card.class), any(com.github.laxika.magicalvibes.model.Zone.class), any(UUID.class),
                        any(ManaPool.class), anyInt()))
                .thenAnswer(inv -> actionAvailabilityService.isCardPlayable(inv.getArgument(0), inv.getArgument(1),
                        inv.getArgument(2), inv.getArgument(5), inv.getArgument(6)));
    }

    /**
     * Answers {@link GameActionAvailabilityService#potentialManaService()}, which every AI decision
     * engine and {@code GameSimulator} reads its mana model off in the constructor — an unstubbed
     * mock hands them a null model and the first planning call fails with an NPE. Activation
     * legality is the engine's answer, which these mock-wired suites do not stage, so allow every
     * ability and index them as printed, followed by the mana abilities of the card's basic land types (CR 305.6).
     *
     * <p>Separate from {@link #install} for the suites that stage their own
     * {@code isCardPlayable} answer and only need the mana model.
     */
    static void installPotentialManaService(GameActionAvailabilityService actionAvailabilityService,
                                            GameQueryService gameQueryService) {
        AbilityActivationService abilityActivationService = Mockito.mock(AbilityActivationService.class);
        Mockito.lenient().when(abilityActivationService.getEffectiveActivatedAbilities(any(), any()))
                .thenAnswer(inv -> ManaAbilities.withIntrinsic(((Permanent) inv.getArgument(1)).getCard()));
        Mockito.lenient().when(abilityActivationService.canActivateAbility(
                        any(), any(), any(), anyInt(), any()))
                .thenReturn(true);
        Mockito.lenient().when(actionAvailabilityService.potentialManaService())
                .thenReturn(new PotentialManaService(gameQueryService, abilityActivationService));
        installLegalHandCasts(actionAvailabilityService);
        runQueryScopesInline(gameQueryService);
    }

    /**
     * Answers {@link GameActionAvailabilityService#legalHandCasts} from the hand and the suite's own
     * {@code isCardPlayable} answer: every land in that hand as a land play (the AI checks its land drops itself), and
     * every other card the mock calls playable with the pool as a cast of its front face.
     */
    static void installLegalHandCasts(GameActionAvailabilityService actionAvailabilityService) {
        Mockito.lenient().when(actionAvailabilityService.legalHandCasts(
                        any(GameData.class), any(UUID.class), any(UUID.class), any(ManaPool.class)))
                .thenAnswer(inv -> {
                    GameData gameData = inv.getArgument(0);
                    UUID playerId = inv.getArgument(1);
                    UUID handOwnerId = inv.getArgument(2);
                    ManaPool pool = inv.getArgument(3);
                    List<Card> hand = gameData.playerHands.getOrDefault(handOwnerId, List.of());
                    List<CastOption> options = new java.util.ArrayList<>();
                    for (int i = 0; i < hand.size(); i++) {
                        Card card = hand.get(i);
                        boolean land = card.hasType(CardType.LAND);
                        if (land || actionAvailabilityService.isCardPlayable(gameData, playerId, card, pool, 0)) {
                            options.add(new CastOption(Zone.HAND, handOwnerId, card.getId(), i,
                                    CastOption.Face.FRONT, CastOption.Route.ZONE_CAST, land));
                        }
                    }
                    return options;
                });
    }

    /**
     * The mana model builds its pools inside {@link GameQueryService#withQueryScope}, which an
     * unstubbed mock answers with null; run the scoped queries directly instead.
     */
    static void runQueryScopesInline(GameQueryService gameQueryService) {
        Mockito.lenient().doAnswer(invocation -> ((Supplier<?>) invocation.getArgument(1)).get())
                .when(gameQueryService).withQueryScope(any(), any());
    }

    /**
     * Board-driven mirror of {@link CastingCostService#costCandidates} for the costs of the card {@code cardId} that
     * take permanents: the caster's permanents its cost consumes ({@code CostEffect.consumedPermanentFilter}), a
     * creature filter judged by the suite's {@code isCreature} stubs or the card's type, an artifact filter by the
     * card's type, any other filter treated as matching every permanent; untapped ones for a tap. A part asking for a
     * fixed number takes exactly that many, a part whose caster picks how many any number of them. A discard offers
     * every other hand card (its predicate treated as satisfied), a graveyard exile the graveyard cards of its type;
     * either takes its count, or {@code xValue} cards for an X cost.
     */
    private static List<CostCandidates> costCandidates(CastingCostService castingCostService,
                                                       GameQueryService gameQueryService, GameData gameData,
                                                       UUID playerId, UUID cardId, int xValue) {
        Card card = gameData.playerHands.values().stream().flatMap(List::stream)
                .filter(candidate -> candidate.getId().equals(cardId)).findFirst().orElse(null);
        if (card == null) {
            return List.of();
        }
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        List<CostCandidates> candidates = new java.util.ArrayList<>();
        for (CastCosts.PayableCost part : castingCostService.additionalCostParts(gameData, playerId, card)) {
            CostCandidates cards = cardCandidates(gameData, playerId, card, part, xValue);
            if (cards != null) {
                candidates.add(cards);
                continue;
            }
            if (part.permanents() == Takes.NONE || !(part.cost() instanceof CostEffect cost)) {
                continue;
            }
            PermanentPredicate filter = cost.consumedPermanentFilter();
            List<UUID> ids = battlefield.stream()
                    .filter(permanent -> part.action() != CostAction.TAP || !permanent.isTapped())
                    .filter(permanent -> filter instanceof PermanentIsCreaturePredicate
                            ? gameQueryService.isCreature(gameData, permanent)
                            || permanent.getCard().hasType(CardType.CREATURE)
                            : !(filter instanceof PermanentIsArtifactPredicate)
                            || permanent.getCard().hasType(CardType.ARTIFACT))
                    .map(Permanent::getId).toList();
            int maximum = part.permanents() == Takes.ONE ? 1 : part.count() > 0 ? part.count() : Integer.MAX_VALUE;
            candidates.add(CostCandidates.ofPermanents(part.key(), part.action(), ids, part.count(), maximum,
                    part.label()));
        }
        return candidates;
    }

    /** The hand or graveyard cards {@code part} of {@code card}'s costs may take, null for a part taking none. */
    private static CostCandidates cardCandidates(GameData gameData, UUID playerId, Card card,
                                                 CastCosts.PayableCost part, int xValue) {
        if (part.handCards() != Takes.NONE && part.cost() instanceof CostEffect cost) {
            List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of()).stream()
                    .filter(candidate -> !candidate.getId().equals(card.getId())).toList();
            int count = cost instanceof DiscardXCardsCost ? xValue : Math.max(1, part.count());
            return CostCandidates.ofCards(part.key(), part.action(), Zone.HAND, hand, count, count, part.label());
        }
        if (part.graveyardCards() != Takes.NONE && part.cost() instanceof ExileCardsFromGraveyardCost exile) {
            List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                    .filter(candidate -> exile.requiredType() == null || candidate.hasType(exile.requiredType()))
                    .toList();
            int count = exile.xForm() ? xValue : exile.count();
            return CostCandidates.ofCards(part.key(), part.action(), Zone.GRAVEYARD, graveyard, count, count,
                    part.label());
        }
        return null;
    }

    /**
     * Board-driven mirror of {@code CastingCostService.canPayAdditionalSpellCosts} for the
     * mock-wired suites: reads the card's SPELL-slot cost effects against the player's
     * battlefield/graveyard using the permanents' own card types (which these tests set directly,
     * matching their {@code gameQueryService.isCreature/isArtifact} stubs). Of the permanent-predicate
     * sacrifice costs only the creature and artifact filters are exercised by the mock suites; the rest are treated
     * as satisfiable.
     */
    private static boolean isDiscardOrMana(AnyOfCost anyOf) {
        return anyOf.alternatives().stream().anyMatch(DiscardCardTypeCost.class::isInstance)
                && anyOf.alternatives().stream().anyMatch(PayManaCost.class::isInstance);
    }

    private static boolean canPayAdditionalSpellCosts(GameData gameData, UUID playerId, Card card) {
        List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
        for (CardEffect effect : card.getCastingCostsAndSpellEffects()) {
            switch (effect) {
                case AnyOfCost anyOf when anyOf.alternatives().stream().anyMatch(PayManaCost.class::isInstance) -> {
                    // Mana option always keeps this cost satisfiable for stub suites.
                }
                case SacrificePermanentCost cost -> {
                    if (cost.sacrificesChosenCreature()
                            && battlefield.stream().noneMatch(p -> p.getCard().hasType(CardType.CREATURE))) return false;
                    if (cost.filter() instanceof PermanentIsArtifactPredicate
                            && battlefield.stream().noneMatch(p -> p.getCard().hasType(CardType.ARTIFACT))) return false;
                }
                case ExileCardsFromGraveyardCost cost when cost.xForm() -> {
                    if (graveyard.stream().noneMatch(c ->
                            cost.requiredType() == null || c.hasType(cost.requiredType()))) return false;
                }
                case ExileCardsFromGraveyardCost cost when cost.exactCount() -> {
                    long matchingCount = graveyard.stream()
                            .filter(c -> cost.requiredType() == null || c.hasType(cost.requiredType()))
                            .count();
                    if (matchingCount < cost.count()) return false;
                }
                case DiscardCardTypeCost ignored -> {
                    // Predicate treated as satisfiable (like permanent-predicate sacrifice costs);
                    // the spell itself can never be its own discard, so another card is required.
                    List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
                    if (hand.stream().noneMatch(c -> !c.getId().equals(card.getId()))) return false;
                }
                default -> { }
            }
        }
        return true;
    }
}
