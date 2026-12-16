package com.github.laxika.magicalvibes.service;

import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.PlayerRestriction;
import com.github.laxika.magicalvibes.model.AlternateHandCast;

import com.github.laxika.magicalvibes.model.*;
import com.github.laxika.magicalvibes.model.effect.*;
import com.github.laxika.magicalvibes.model.filter.CardHasNoAbilitiesPredicate;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingCostService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.cast.PotentialManaService;
import com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService;
import com.github.laxika.magicalvibes.service.effect.HandCastCardCharacteristicsService;
import com.github.laxika.magicalvibes.service.effect.normalfx.SplitCardCastSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.function.Predicate;
import com.github.laxika.magicalvibes.model.effect.GrantedCardAbilityEffect;

/**
 * Pure rules query for actions a player can legally take from the current authoritative state.
 *
 * <p>This service constructs no networking views and performs no mutation. It is shared by
 * engine action validation, AI planning, and the human player-view projector.
 */
@Service
public class GameActionAvailabilityService {

    private static final Set<CardSubtype> SEANCE_BOARD_SUBTYPES = Set.of(CardSubtype.DEMON, CardSubtype.SPIRIT);

    private final GameQueryService gameQueryService;
    private final ValidTargetService validTargetService;
    private final CastingCostService castingCostService;
    private final CastingPermissionService castingPermissionService;
    private final PotentialManaService potentialManaService;
    private final AdditionalSpellCostService additionalSpellCostService;
    private final PredicateEvaluationService predicateEvaluationService;
    /**
     * Who may activate an ability, and the effective ability list. Injected {@code @Lazy} for the same construction
     * cycle {@link PotentialManaService} breaks: {@code AbilityActivationService} reaches back here.
     */
    private final AbilityActivationService abilityActivationService;
    private final ManaSpendRules manaSpendRules;

    @Autowired
    public GameActionAvailabilityService(GameQueryService gameQueryService,
                                         ValidTargetService validTargetService,
                                         CastingCostService castingCostService,
                                         CastingPermissionService castingPermissionService,
                                         PotentialManaService potentialManaService,
                                         AdditionalSpellCostService additionalSpellCostService,
                                         PredicateEvaluationService predicateEvaluationService,
                                         @Lazy AbilityActivationService abilityActivationService,
                                         ManaSpendRules manaSpendRules) {
        this.gameQueryService = gameQueryService;
        this.validTargetService = validTargetService;
        this.castingCostService = castingCostService;
        this.castingPermissionService = castingPermissionService;
        this.potentialManaService = potentialManaService;
        this.additionalSpellCostService = additionalSpellCostService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.abilityActivationService = abilityActivationService;
        this.manaSpendRules = manaSpendRules;
    }

    /** Compatibility constructor for focused service tests that predate additional-cost queries. */
    public GameActionAvailabilityService(GameQueryService gameQueryService,
                                         ValidTargetService validTargetService,
                                         CastingCostService castingCostService,
                                         CastingPermissionService castingPermissionService,
                                         PotentialManaService potentialManaService,
                                         PredicateEvaluationService predicateEvaluationService,
                                         AbilityActivationService abilityActivationService) {
        this(gameQueryService, validTargetService, castingCostService, castingPermissionService,
                potentialManaService, new AdditionalSpellCostService(gameQueryService, predicateEvaluationService),
                predicateEvaluationService, abilityActivationService,
                new ManaSpendRules(gameQueryService, predicateEvaluationService));
    }

    /**
     * The potential-mana model this service answers playability with. Exposed so AI planning shares
     * the one instance rather than building a second: a planner that disagrees with this service
     * about what can be tapped disagrees with the server about what can be cast.
     */
    public PotentialManaService potentialManaService() {
        return potentialManaService;
    }

    private boolean isSeanceBoardSpell(GameData gameData, UUID playerId, Card card) {
        return card.hasType(CardType.INSTANT)
                || card.hasType(CardType.SORCERY)
                || gameQueryService.getCardSubtypes(card, gameData, playerId).stream()
                .anyMatch(SEANCE_BOARD_SUBTYPES::contains);
    }

    public List<Integer> getPlayableCardIndices(GameData gameData, UUID playerId) {
        return getPlayableCardIndices(gameData, playerId, 0);
    }

    public List<Integer> getPlayableCardIndices(GameData gameData, UUID playerId, int extraConvokeMana) {
        return gameQueryService.withQueryScope(gameData,
                () -> getPlayableCardIndices(
                        gameData, playerId, extraConvokeMana, gameData.playerManaPools.get(playerId)));
    }

    /**
     * Indices of {@code handOwnerId}'s hand that {@code playerId} could play right now with their current mana pool,
     * while Sen Triplets lets them play lands and cast spells from that hand. Empty when they have no such
     * permission.
     */
    public List<Integer> getPlayableIndicesFromHandOf(GameData gameData, UUID playerId, UUID handOwnerId) {
        return playableIndicesFromHandOf(gameData, playerId, handOwnerId, false);
    }

    /**
     * Like {@link #getPlayableIndicesFromHandOf}, also counting the mana the player could add by tapping their
     * untapped mana sources.
     */
    public List<Integer> getPotentialPlayableIndicesFromHandOf(GameData gameData, UUID playerId, UUID handOwnerId) {
        return playableIndicesFromHandOf(gameData, playerId, handOwnerId, true);
    }

    private List<Integer> playableIndicesFromHandOf(GameData gameData, UUID playerId, UUID handOwnerId,
                                                    boolean includeUntappedSources) {
        if (!gameData.canPlayFromHandOf(playerId, handOwnerId) || gameData.foreignHandPlayPlayerId != null
                || playerId.equals(gameData.commandCastPlayerId)) {
            return List.of();
        }
        gameData.foreignHandPlayPlayerId = playerId;
        gameData.foreignHandOwnerId = handOwnerId;
        try {
            List<Integer> strict = getPlayableCardIndices(gameData, playerId);
            return includeUntappedSources ? getPotentialPlayableCardIndices(gameData, playerId, strict) : strict;
        } finally {
            gameData.foreignHandPlayPlayerId = null;
            gameData.foreignHandOwnerId = null;
        }
    }

    public List<Integer> getPlayableForetellIndices(GameData gameData, UUID playerId) {
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()
                || !playerId.equals(gameQueryService.getPriorityPlayerId(gameData))
                || (!playerId.equals(gameData.activePlayerId)
                && !castingCostService.canForetellDuringAnyTurn(gameData, playerId))) {
            return List.of();
        }
        List<Card> hand = gameData.playerHands.getOrDefault(playerId, List.of());
        ManaPool pool = gameData.playerManaPools.get(playerId);
        if (pool == null) return List.of();
        ManaCost actionCost = castingCostService.getForetellActionCost(gameData, playerId);
        List<Integer> playable = new ArrayList<>();
        for (int i = 0; i < hand.size(); i++) {
            if (castingCostService.canForetellCard(gameData, playerId, hand.get(i))
                    && actionCost.canPayForForetell(pool)) {
                playable.add(i);
            }
        }
        return playable;
    }

    /**
     * Hand indices castable right now if the player also taps their untapped mana sources
     * (MTGO-style click-to-cast). Checked against the potential pool from
     * {@link PotentialManaService#buildVirtualManaPool}, then unioned with the strictly
     * affordable indices (restricted-bucket mana such as artifact-only colorless isn't
     * carried into the virtual pool, so the strict list isn't always a subset).
     */
    public List<Integer> getPotentialPlayableCardIndices(GameData gameData, UUID playerId, List<Integer> strictIndices) {
        return gameQueryService.withQueryScope(gameData,
                () -> getPotentialPlayableCardIndicesWithinQueryScope(
                        gameData, playerId, strictIndices));
    }

    private List<Integer> getPotentialPlayableCardIndicesWithinQueryScope(
            GameData gameData, UUID playerId, List<Integer> strictIndices) {
        // Same gating as getPlayableCardIndices — skip the virtual-pool build for the
        // player who could not act anyway.
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()
                || !playerId.equals(gameQueryService.getPriorityPlayerId(gameData))) {
            return new ArrayList<>(strictIndices);
        }
        List<Integer> potential = getPlayableCardIndices(gameData, playerId, 0,
                potentialManaService.buildVirtualManaPool(gameData, playerId));
        for (Integer i : strictIndices) {
            if (!potential.contains(i)) {
                potential.add(i);
            }
        }
        potential.sort(Integer::compareTo);
        return potential;
    }

    /** Total mana the player could have available after tapping every untapped mana source. */
    public int getPotentialManaTotal(GameData gameData, UUID playerId) {
        int potential = potentialManaService.buildVirtualManaPool(gameData, playerId).getTotal();
        ManaPool current = gameData.playerManaPools.get(playerId);
        return potential + (current == null ? 0 : current.getSpellOnlyManaTotal()
                + current.getAbilityOnlyManaTotal() + current.getLandAbilityOnlyManaTotal());
    }

    /**
     * Ability indices per battlefield permanent whose mana cost the player could cover after
     * tapping every untapped mana source — the activated-ability counterpart of
     * {@link #getPotentialPlayableCardIndices} for the MTGO-style payment flow. Only mana
     * affordability and the source's own counter gate are checked (the client already gates tap
     * state, summoning sickness and loyalty); abilities without a mana cost are omitted, and X is
     * priced at 0 like the card list does. For a {T}-cost ability the source's own mana production
     * is excluded, since it can't be tapped both for mana and for the ability's tap cost. The full
     * pool and those without a source share one {@link PotentialManaService.SourceChecks}: nothing
     * changes between the builds, so each source is judged once rather than once per pool. Other
     * players' permanents are listed with only the abilities the player may activate on them
     * ("any player may activate this ability"), keyed by permanent ID like the player's own.
     */
    public Map<UUID, List<Integer>> getPotentialPayableAbilityIndices(GameData gameData, UUID playerId) {
        // Same gating as getPotentialPlayableCardIndices — skip the virtual-pool build for the
        // player who could not act anyway.
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()
                || !playerId.equals(gameQueryService.getPriorityPlayerId(gameData))) {
            return Map.of();
        }
        List<Permanent> candidates = new ArrayList<>();
        for (Map.Entry<UUID, List<Permanent>> entry : gameData.playerBattlefields.entrySet()) {
            boolean own = entry.getKey().equals(playerId);
            for (Permanent perm : entry.getValue()) {
                if (own || perm.getCard().getActivatedAbilities(Zone.BATTLEFIELD).stream()
                        .anyMatch(ActivatedAbility::isActivatableByAnyPlayer)) {
                    candidates.add(perm);
                }
            }
        }
        if (candidates.isEmpty()) {
            return Map.of();
        }
        PotentialManaService.SourceChecks sourceChecks = new PotentialManaService.SourceChecks();
        VirtualManaPool fullPool = potentialManaService.buildVirtualManaPool(gameData, playerId, null, sourceChecks);
        fullPool.promoteArtifactSpellOrAbilityOnlyMana();
        if (gameQueryService.canSpendManaAsAnyColor(gameData, playerId)) {
            fullPool = new VirtualManaPool(fullPool);
            fullPool.setAllManaSpendableAsAnyColor(true);
        }
        Map<UUID, List<Integer>> result = new HashMap<>();
        List<Permanent> ownBattlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
        for (Permanent perm : candidates) {
            if (perm.isFaceDown()) {
                continue;
            }
            boolean own = ownBattlefield.contains(perm);
            List<ActivatedAbility> abilities = perm.getCard().getActivatedAbilities(Zone.BATTLEFIELD);
            List<Integer> payable = new ArrayList<>();
            VirtualManaPool poolWithoutSource = null;
            VirtualManaPool specialActionPool = null;
            for (int i = 0; i < abilities.size(); i++) {
                ActivatedAbility ability = abilities.get(i);
                if (!own && !ability.isActivatableByAnyPlayer()
                        || !abilityActivationService.permitsActivator(gameData, playerId, perm, ability)) {
                    continue;
                }
                if (castingPermissionService.isSplitSecondActive(gameData)
                        && !com.github.laxika.magicalvibes.service.ability.AbilityActivationService.isManaAbility(ability)) {
                    continue;
                }
                String abilityManaCost = effectiveAbilityManaCost(gameData, perm, ability);
                if (abilityManaCost == null
                        || !PotentialManaService.meetsRequiredSourceCounters(ability, perm)) {
                    continue;
                }
                if (castingCostService.paysZeroRatherThanAbilityCost(gameData, playerId, ability)) {
                    payable.add(i);
                    continue;
                }
                if (ability.isSpecialAction()) {
                    if (specialActionPool == null) {
                        specialActionPool = potentialManaService.buildVirtualManaPoolForSpecialAction(gameData, playerId);
                        if (gameQueryService.canSpendManaAsAnyColor(gameData, playerId)) {
                            specialActionPool.setAllManaSpendableAsAnyColor(true);
                        }
                    }
                    ManaCost specialActionCost = new ManaCost(abilityManaCost);
                    if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
                        specialActionCost = specialActionCost.withBlackManaAsPhyrexian();
                    }
                    if (specialActionCost.canPayForSpecialAction(specialActionPool)) {
                        payable.add(i);
                    }
                    continue;
                }
                VirtualManaPool pool = fullPool;
                if (ability.isRequiresTap()) {
                    if (poolWithoutSource == null) {
                        poolWithoutSource = potentialManaService.buildVirtualManaPool(gameData, playerId, perm.getId(),
                                sourceChecks);
                        poolWithoutSource.promoteArtifactSpellOrAbilityOnlyMana();
                        if (gameQueryService.canSpendManaAsAnyColor(gameData, playerId)) {
                            poolWithoutSource.setAllManaSpendableAsAnyColor(true);
                        }
                    }
                    pool = poolWithoutSource;
                }
                if (!pool.getUnitRestrictions().isEmpty()) {
                    pool = new VirtualManaPool(pool);
                    manaSpendRules.openPayment(gameData, playerId, pool,
                            ManaPaidFor.ability(perm, ability.isPowerUpAbility()));
                }
                ManaCost manaCost = new ManaCost(abilityManaCost);
                if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
                    manaCost = manaCost.withBlackManaAsPhyrexian();
                }
                boolean artifactCtx = gameQueryService.isArtifact(gameData, perm);
                boolean myrCtx = perm.getCard().getSubtypes().contains(CardSubtype.MYR);
                boolean powerstoneCtx = pool.getPowerstoneOnlyColorless() > 0;
                Set<CardSubtype> soaCtx = new HashSet<>(perm.getCard().getSubtypes());
                soaCtx.addAll(gameQueryService.getEffectiveSubtypes(gameData, perm));
                Set<CardSubtype> creatureSourceSoaCtx = gameQueryService.isCreature(gameData, perm)
                        ? soaCtx : Set.of();
                boolean colorlessPermanentContext = gameQueryService.getEffectiveColors(gameData, perm).isEmpty();
                if (manaCost.canPay(pool, 0, artifactCtx, myrCtx, false, false, false, null,
                        soaCtx, false, artifactCtx, false, false, Set.of(), creatureSourceSoaCtx,
                        powerstoneCtx, colorlessPermanentContext)) {
                    payable.add(i);
                }
            }
            if (!payable.isEmpty()) {
                result.put(perm.getId(), payable);
            }
        }
        return result;
    }

    /**
     * For each battlefield permanent, the indices of the abilities the client offers {@code playerId} that they may
     * not activate because of who may activate them; see {@link AbilityActivationService#getBarredAbilityIndices}.
     */
    public Map<UUID, List<Integer>> getBarredAbilityIndices(GameData gameData, UUID playerId) {
        return abilityActivationService.getBarredAbilityIndices(gameData, playerId);
    }

    private String effectiveAbilityManaCost(GameData gameData, Permanent source, ActivatedAbility ability) {
        if (!ability.isManaCostOfEnchantedPermanent()) {
            return ability.getManaCost();
        }
        if (!source.isAttached()) {
            return null;
        }
        Permanent enchanted = gameQueryService.findPermanentById(gameData, source.getAttachedTo());
        if (enchanted == null) {
            return null;
        }
        Card enchantedCard = enchanted.getCard();
        Card enchantedOriginal = enchanted.getOriginalCard();
        ManaCost enchantedCost = gameData.manaCostOf(enchantedCard,
                enchantedOriginal != null ? enchantedOriginal.getId() : enchantedCard.getId());
        return enchantedCost == null ? null : enchantedCost.toManaCostString();
    }

    private List<Integer> getPlayableCardIndices(GameData gameData, UUID playerId, int extraConvokeMana, ManaPool pool) {
        List<Integer> playable = new ArrayList<>();
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()) {
            return playable;
        }

        UUID priorityHolder = gameQueryService.getPriorityPlayerId(gameData);
        if (!playerId.equals(priorityHolder)) {
            return playable;
        }

        List<Card> hand = gameData.castingSourceCards(playerId);
        if (hand == null) {
            return playable;
        }

        SpellPlayabilityContext ctx = buildSpellPlayabilityContext(gameData, playerId);
        for (int i = 0; i < hand.size(); i++) {
            Card effectiveCard = HandCastCardCharacteristicsService.effectiveCard(
                    gameData, playerId, hand.get(i), gameQueryService);
            if (isCardPlayable(gameData, playerId, effectiveCard, pool, extraConvokeMana, 0, ctx)
                    || (effectiveCard != hand.get(i)
                    && isCardPlayable(gameData, playerId, hand.get(i), pool, extraConvokeMana, 0, ctx))
                    || isSecondGrantedAdventurePlayable(gameData, playerId, hand.get(i), pool, extraConvokeMana,
                    ctx)) {
                playable.add(i);
            }
        }

        // MTG rule 601.2b: "as an additional cost, discard a card" — need another card in hand
        // (matching the cost's predicate) to discard; the spell itself can never be its own discard.
        // Discard-or-pay-mana (Lightning Axe) stays playable when the mana option is affordable.
        playable.removeIf(i -> {
            Card card = HandCastCardCharacteristicsService.effectiveCard(
                    gameData, playerId, hand.get(i), gameQueryService);
            List<Integer> discardable = castingCostService.validDiscardCostIndices(gameData, playerId, card);
            if (discardable == null || !discardable.isEmpty()) {
                return false;
            }
            return !castingCostService.canPayAdditionalSpellCosts(gameData, playerId, card);
        });

        return playable;
    }

    /**
     * Whether {@code card}, which has an Adventure of its own, can be cast as the second Adventure a static effect
     * grants it (Starting Town NPC), which its caster may choose instead (CR 716.3), judged by that Adventure's
     * characteristics alone (CR 716.3a).
     */
    private boolean isSecondGrantedAdventurePlayable(GameData gameData, UUID playerId, Card card, ManaPool pool,
                                                     int extraConvokeMana, SpellPlayabilityContext ctx) {
        Card granted = HandCastCardCharacteristicsService.effectiveCardWithSecondGrantedAdventure(
                gameData, playerId, card, gameQueryService);
        return granted != null && granted.getBackFaceCard() != null
                && gameData.castingSourceZone(playerId) == Zone.HAND && !gameData.isForeignHandPlay(playerId)
                && isCardPlayable(gameData, playerId, granted.getBackFaceCard(), pool, extraConvokeMana, 0, ctx);
    }

    /**
     * Pure single-card playability query: could {@code playerId} legally play {@code card} right
     * now if their mana pool were {@code pool}? Applies exactly the checks that decide
     * {@link #getPlayableCardIndices} membership — timing, casting permissions, spell limits,
     * affordability with every cost modifier and alternative-cost route, target availability
     * (CR 601.2c), graveyard-exile additional costs (CR 601.2b) and the legendary-sorcery rule
     * (CR 205.4e) — but not the status/awaiting-input/priority gating (callers such as the AI
     * check priority themselves and may evaluate hypothetical pools). Never mutates game state.
     *
     * @param pool                  the pool to check affordability against (the AI passes a
     *                              virtual pool of producible mana)
     * @param additionalGenericCost extra generic mana required (e.g. targeting tax); 0 when unknown
     */
    public List<Card> getPlayableCommanders(GameData gameData, UUID playerId) {
        if (gameData.status != com.github.laxika.magicalvibes.model.GameStatus.RUNNING
                || gameData.interaction.isAwaitingInput() || !playerId.equals(gameQueryService.getPriorityPlayerId(gameData))) return List.of();
        UUID oldPlayer = gameData.commandCastPlayerId, oldCard = gameData.commandCastCardId;
        try {
            List<Card> result = new java.util.ArrayList<>();
            for (Card card : gameData.playerCommandZones.getOrDefault(playerId, List.of())) {
                gameData.commandCastPlayerId = playerId;
                gameData.commandCastCardId = card.getId();
                if (gameData.isCommander(card.getId()) && !card.hasType(CardType.LAND)
                        && gameQueryService.canCastSpellFromZone(gameData, card, com.github.laxika.magicalvibes.model.Zone.COMMAND, playerId)
                        && isCardPlayable(gameData, playerId, card, gameData.playerManaPools.get(playerId), 0)) result.add(card);
            }
            return result;
        } finally { gameData.commandCastPlayerId = oldPlayer; gameData.commandCastCardId = oldCard; }
    }

    /**
     * One pending "unless [that player] pays [cost] before that step" obligation of a delayed
     * triggered ability that a player may pay off as a special action (CR 116.2c), stopping the
     * ability from triggering.
     *
     * @param obligation the delayed triggered ability the payment removes
     * @param affectedId the player or planeswalker the delayed ability would affect
     */
    public record DelayedTriggerPayment(TemporaryGlobalTriggeredAbility obligation, Card sourceCard, UUID affectedId,
                                        String manaCost) {
    }

    /**
     * Every outstanding delayed-trigger payment {@code playerId} is the one allowed to make, whatever
     * the timing or the mana available: Quenchable Fire's (the damaged player, or the current
     * controller of the damaged planeswalker), Sabertooth Cobra's (the poisoned player) and Nafs Asp's
     * or Glass Asp's (the damaged player, before their next draw step). An obligation stays payable
     * until its step begins and it triggers, which is "before that step". Identical obligations (one
     * source damaging the same player twice) are each listed, and a payment removes only one.
     */
    public List<DelayedTriggerPayment> getDelayedTriggerPaymentsOwedBy(GameData gameData, UUID playerId) {
        List<DelayedTriggerPayment> payments = new ArrayList<>();
        for (TemporaryGlobalTriggeredAbility delayed : List.copyOf(gameData.temporaryGlobalTriggeredAbilities)) {
            if (delayed.payToPrevent() == null) {
                continue;
            }
            UUID affectedId = delayed.watchedPlayerId() != null ? delayed.watchedPlayerId()
                    : delayed.watchedPermanentId();
            UUID payerId = delayed.watchedPlayerId() != null ? delayed.watchedPlayerId()
                    : gameQueryService.findPermanentController(gameData, delayed.watchedPermanentId());
            if (playerId.equals(payerId)) {
                payments.add(new DelayedTriggerPayment(delayed, delayed.sourceCard(), affectedId,
                        delayed.payToPrevent()));
            }
        }
        return payments;
    }

    /**
     * The delayed-trigger payments {@code playerId} can make right now: the game is running, no input
     * is awaited, the player holds priority (CR 116.2c) and the cost is payable from the mana pool
     * or from mana the player could still produce.
     */
    public List<DelayedTriggerPayment> getAvailableDelayedTriggerPayments(GameData gameData, UUID playerId) {
        if (gameData.status != com.github.laxika.magicalvibes.model.GameStatus.RUNNING
                || gameData.interaction.isAwaitingInput()
                || !playerId.equals(gameQueryService.getPriorityPlayerId(gameData))) {
            return List.of();
        }
        List<DelayedTriggerPayment> owed = getDelayedTriggerPaymentsOwedBy(gameData, playerId);
        if (owed.isEmpty()) return List.of();
        ManaPool pool = gameData.playerManaPools.get(playerId);
        ManaPool potential = potentialManaService.buildVirtualManaPoolForSpecialAction(gameData, playerId);
        return owed.stream()
                .filter(payment -> {
                    ManaCost cost = new ManaCost(payment.manaCost());
                    return (pool != null && cost.canPayForSpecialAction(pool))
                            || cost.canPayForSpecialAction(potential);
                })
                .toList();
    }

    public boolean isCardPlayable(GameData gameData, UUID playerId, Card card, ManaPool pool, int additionalGenericCost) {
        card = HandCastCardCharacteristicsService.effectiveCardIfInHand(
                gameData, playerId, card, gameQueryService);
        return isCardPlayable(gameData, playerId, card, pool, 0, additionalGenericCost,
                buildSpellPlayabilityContext(gameData, playerId));
    }

    /**
     * Playability of {@code card} exactly as given, without applying hand-cast substitutions from
     * static effects. Used to decide whether an optional "cast as though" characteristic is usable.
     */
    public boolean isCardPlayableAsPrinted(GameData gameData, UUID playerId, Card card,
                                           ManaPool pool, int additionalGenericCost) {
        return isCardPlayable(gameData, playerId, card, pool, 0, additionalGenericCost,
                buildSpellPlayabilityContext(gameData, playerId));
    }

    public boolean isCardPlayableWithDeclaredTargets(GameData gameData, UUID playerId, Card card,
                                                     ManaPool pool, int additionalGenericCost) {
        card = HandCastCardCharacteristicsService.effectiveCardIfInHand(
                gameData, playerId, card, gameQueryService);
        return isCardPlayableForFace(gameData, playerId, card, pool, 0, additionalGenericCost,
                buildSpellPlayabilityContext(gameData, playerId), true);
    }

    /** Per-player values shared by every card's playability check; computed once per hand scan. */
    private record SpellPlayabilityContext(boolean isActivePlayer, boolean isMainPhase, boolean stackEmpty,
                                           int landsPlayed, boolean cantCastDueToAttack,
                                           Set<CardType> restrictedSpellTypes, Set<String> forbiddenCardNames,
                                           CastingCostService.CostModifierSnapshot costSnapshot,
                                           List<Permanent> battlefield) {
    }

    private SpellPlayabilityContext buildSpellPlayabilityContext(GameData gameData, UUID playerId) {
        if (gameData.wordOfCommandCastingCard && playerId.equals(gameData.wordOfCommandControlledPlayerId)) {
            // The chosen card is played during Word of Command's resolution, ignoring timing (CR 608.2g).
            return new SpellPlayabilityContext(
                    true, true, true,
                    gameData.landDropsUsedThisTurn(playerId),
                    castingPermissionService.isPlayerPreventedFromCasting(gameData, playerId),
                    castingPermissionService.getRestrictedSpellTypes(gameData, playerId),
                    castingPermissionService.getForbiddenCardNames(gameData, playerId),
                    castingCostService.buildCostModifierSnapshot(gameData, playerId),
                    gameData.playerBattlefields.get(playerId));
        }
        return new SpellPlayabilityContext(
                playerId.equals(gameData.activePlayerId),
                gameData.currentStep == TurnStep.PRECOMBAT_MAIN || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN,
                gameData.stack.isEmpty(),
                gameData.landDropsUsedThisTurn(playerId),
                castingPermissionService.isPlayerPreventedFromCasting(gameData, playerId),
                castingPermissionService.getRestrictedSpellTypes(gameData, playerId),
                castingPermissionService.getForbiddenCardNames(gameData, playerId),
                castingCostService.buildCostModifierSnapshot(gameData, playerId),
                gameData.playerBattlefields.get(playerId));
    }

    private boolean isCardPlayable(GameData gameData, UUID playerId, Card card, ManaPool pool,
                                   int extraConvokeMana, int additionalGenericCost, SpellPlayabilityContext ctx) {
        if (card.isModalDoubleFaced() && card.getBackFaceCard() != null) {
            // The back face is judged under the card's identity, so what the card perpetually has applies to it too
            // (CR 712.8c).
            return isCardPlayableForFace(gameData, playerId, card, pool, extraConvokeMana,
                    additionalGenericCost, ctx, false)
                    || isCardPlayableForFace(gameData, playerId, card.createRuntimeCopyWithFace(card.getBackFaceCard()),
                    pool, extraConvokeMana, additionalGenericCost, ctx, false);
        }
        return isCardPlayableForFace(gameData, playerId, card, pool, extraConvokeMana,
                additionalGenericCost, ctx, false);
    }

    private boolean isCardPlayableForFace(GameData gameData, UUID playerId, Card card, ManaPool pool,
                                          int extraConvokeMana, int additionalGenericCost,
                                          SpellPlayabilityContext ctx, boolean targetsAlreadyDeclared) {
        if (card.getType() != null && card.getType().isPlanar()) return false;
        if (!card.hasType(CardType.LAND)
                && gameQueryService.getEffectiveCardColors(gameData, card).isEmpty()
                && pool.getColorlessSpellOnlyMana() > 0) {
            pool = pool instanceof VirtualManaPool virtual
                    ? new VirtualManaPool(virtual) : new ManaPool(pool);
            pool.promoteColorlessSpellOnlyMana();
        }
        if (card.hasType(CardType.CREATURE)
                && predicateEvaluationService.matchesCardPredicate(card, new CardHasNoAbilitiesPredicate(), null, gameData)
                && pool.getCreatureSpellWithoutAbilitiesOnlyManaTotal() > 0) {
            pool = pool instanceof VirtualManaPool virtual
                    ? new VirtualManaPool(virtual) : new ManaPool(pool);
            pool.promoteCreatureSpellWithoutAbilitiesOnlyMana();
        }
        if (card.hasType(CardType.CREATURE)
                && gameQueryService.getEffectiveCardColors(gameData, card).contains(CardColor.BLUE)
                && pool.getBlueCreatureSpellOnlyManaTotal() > 0) {
            pool = pool instanceof VirtualManaPool virtual
                    ? new VirtualManaPool(virtual) : new ManaPool(pool);
            pool.promoteBlueCreatureSpellOnlyMana();
        }
        boolean instantOrSorcery = card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY);
        if (instantOrSorcery
                && (!pool.isInstantSorceryOrClassLevelManaUsableForInstantSorcery()
                || pool.getKickedOrInstantSorceryOnlyManaTotal() > 0)) {
            pool = pool instanceof VirtualManaPool virtual
                    ? new VirtualManaPool(virtual) : new ManaPool(pool);
            pool.setInstantSorceryOrClassLevelManaUsableForInstantSorcery(true);
            pool.setKickedOrInstantSorceryOnlyManaUsableForKickedSpell(false);
            pool.setKickedOrInstantSorceryOnlyManaUsableForInstantSorcery(true);
        }
        if (card.getCastingOption(ForetellCast.class).isPresent()
                && pool.getForetellSpellOnlyManaTotal() > 0) {
            pool = pool instanceof VirtualManaPool virtual
                    ? new VirtualManaPool(virtual)
                    : new ManaPool(pool);
            pool.promoteForetellSpellOnlyMana();
        }

        if ((card.getCastingOption(OmenCast.class).isPresent()
                || card.getCastingOption(AdventureCast.class).isPresent()) && card.getBackFaceCard() != null
                && isCardPlayable(gameData, playerId, card.getBackFaceCard(), pool,
                extraConvokeMana, additionalGenericCost, ctx)) {
            return true;
        }
        if (card.getCastingOption(AdventureCast.class).isPresent() && card.getBackFaceCard() != null
                && isCardPlayable(gameData, playerId, card.getBackFaceCard(), pool,
                extraConvokeMana, additionalGenericCost, ctx)) {
            return true;
        }
        if (card.getCastingOption(AdventureCast.class).isPresent() && card.getBackFaceCard() != null
                && isCardPlayable(gameData, playerId, card.getBackFaceCard(), pool,
                extraConvokeMana, additionalGenericCost, ctx)) {
            return true;
        }
        if (playerId.equals(gameData.commandCastPlayerId)) {
            pool = pool instanceof VirtualManaPool virtual ? new VirtualManaPool(virtual) : new ManaPool(pool);
            pool.promoteNonHandSpellOnlyMana();
        }
        if (card.getOwnerId() != null && !playerId.equals(card.getOwnerId())
                && pool.getNonOwnedSpellOnlyManaTotal() > 0) {
            pool = pool instanceof VirtualManaPool virtual ? new VirtualManaPool(virtual) : new ManaPool(pool);
            pool.promoteNonOwnedSpellOnlyMana();
        }
        if (gameData.playerCommanders.getOrDefault(playerId, List.of()).stream()
                .anyMatch(commander -> commander.getId().equals(card.getId()))) {
            pool = pool instanceof VirtualManaPool virtual ? new VirtualManaPool(virtual) : new ManaPool(pool);
            manaSpendRules.openPayment(gameData, playerId, pool, new ManaPaidFor.Spell(card));
        }
        // Sunglasses of Urza: reflect the "spend white as red" permission for affordability without
        // mutating the caller's pool. Only copy when the player actually has the permission (rare).
        if (gameQueryService.canSpendWhiteManaAsRed(gameData, playerId) && !pool.isWhiteSpendableAsRed()) {
            ManaPool flagged = new ManaPool(pool);
            flagged.setWhiteSpendableAsRed(true);
            pool = flagged;
        }
        // Celestial Dawn: same treatment for the "white as any color, everything else as colorless"
        // permission — it changes affordability in both directions, so it must be reflected here.
        if (gameQueryService.canSpendWhiteManaAsAnyColor(gameData, playerId) && !pool.isWhiteSpendableAsAnyColor()) {
            ManaPool flagged = new ManaPool(pool);
            flagged.setWhiteSpendableAsAnyColor(true);
            pool = flagged;
        }
        if (gameQueryService.canSpendWhiteManaAsAnyColorWithoutRestriction(gameData, playerId)
                && !pool.isWhiteSpendableAsAnyColorWithoutRestriction()) {
            ManaPool flagged = pool instanceof VirtualManaPool virtual
                    ? new VirtualManaPool(virtual) : new ManaPool(pool);
            flagged.setWhiteSpendableAsAnyColorWithoutRestriction(true);
            pool = flagged;
        }
        if ((gameQueryService.canSpendManaAsAnyColorToCastCard(gameData, playerId, card)
                || castingPermissionService.canSpendManaAsAnyColorToCastFromBattlefield(gameData, playerId, card)
                || castingPermissionService.spendsManaAsThoughAnyColorFromLibraryTop(gameData, playerId, card))
                && !pool.isAllManaSpendableAsAnyColor()) {
            ManaPool flagged = pool instanceof VirtualManaPool virtual
                    ? new VirtualManaPool(virtual) : new ManaPool(pool);
            flagged.setAllManaSpendableAsAnyColor(true);
            pool = flagged;
        }
        var effectiveCardColors = gameQueryService.getEffectiveCardColors(gameData, card);
        if (effectiveCardColors.size() >= 2 && pool.getMulticoloredSpellOnlyManaTotal() > 0
                || effectiveCardColors.size() == 1 && pool.getMonocoloredSpellOnlyManaTotal() > 0) {
            pool = pool instanceof VirtualManaPool virtual
                    ? new VirtualManaPool(virtual) : new ManaPool(pool);
            if (effectiveCardColors.size() >= 2) {
                pool.promoteMulticoloredSpellOnlyMana();
            } else {
                pool.promoteMonocoloredSpellOnlyMana(ManaColor.valueOf(
                        effectiveCardColors.iterator().next().name()));
            }
        }
        if (!card.hasType(CardType.CREATURE) && pool.getNoncreatureSpellOnlyManaTotal() > 0) {
            pool = pool instanceof VirtualManaPool virtual
                    ? new VirtualManaPool(virtual) : new ManaPool(pool);
            pool.promoteNoncreatureSpellOnlyMana();
        }
        if (gameQueryService.getEffectiveCardColors(gameData, card).size() == 3
                && pool.getExactlyThreeColorSpellOnlyManaTotal() > 0) {
            pool = pool instanceof VirtualManaPool virtual
                    ? new VirtualManaPool(virtual) : new ManaPool(pool);
            pool.promoteExactlyThreeColorSpellOnlyMana();
        }
        if (card.hasType(CardType.CREATURE) && pool.getCreatureSpellOrAbilityManaTotal() > 0) {
            pool = pool instanceof VirtualManaPool virtual
                    ? new VirtualManaPool(virtual)
                    : new ManaPool(pool);
            pool.promoteCreatureSpellOrAbilityMana();
        }
        if ((card.hasType(CardType.CREATURE) || card.hasType(CardType.ENCHANTMENT))
                && pool.getCreatureOrEnchantmentSpellOnlyManaTotal() > 0) {
            pool = pool instanceof VirtualManaPool virtual
                    ? new VirtualManaPool(virtual)
                    : new ManaPool(pool);
            pool.promoteCreatureOrEnchantmentSpellOnlyMana();
        }
        if (card.hasType(CardType.ENCHANTMENT)
                && pool.getEnchantmentOrRoomUnlockOrTurnFaceUpManaTotal() > 0) {
            pool = pool instanceof VirtualManaPool virtual
                    ? new VirtualManaPool(virtual)
                    : new ManaPool(pool);
            pool.promoteEnchantmentOrRoomUnlockOrTurnFaceUpMana();
        }
        if (card.hasType(CardType.ENCHANTMENT)
                && card.getSubtypes().contains(CardSubtype.ROOM)
                && pool.getRoomSpellsOrUnlocksManaTotal() > 0) {
            pool = pool instanceof VirtualManaPool virtual
                    ? new VirtualManaPool(virtual)
                    : new ManaPool(pool);
            pool.promoteRoomSpellsOrUnlocksMana();
        }
        ManaCost ownManaCost = gameData.manaCostOf(card);
        if ((gameData.manaValueOf(card) >= 5
                || ownManaCost != null && ownManaCost.hasX())
                && pool.getManaValueAtLeastFiveOrXOnlyManaTotal() > 0) {
            pool = pool instanceof VirtualManaPool virtual
                    ? new VirtualManaPool(virtual)
                    : new ManaPool(pool);
            pool.promoteManaValueAtLeastFiveOrXOnlyMana();
        }
        if (ownManaCost != null && ownManaCost.hasX()
                && pool.getXSpellOnlyManaTotal() > 0) {
            pool = pool instanceof VirtualManaPool virtual
                    ? new VirtualManaPool(virtual)
                    : new ManaPool(pool);
            pool.promoteXSpellOnlyMana();
        }
        boolean landPlayable = card.hasType(CardType.LAND)
                && ctx.isActivePlayer()
                && (ctx.isMainPhase() || card.hasType(CardType.CREATURE)
                && castingPermissionService.canCastWithTiming(gameData, playerId, card,
                ctx.isActivePlayer(), false, ctx.stackEmpty()))
                && ctx.landsPlayed() < gameQueryService.getMaxLandsThisTurn(gameData, playerId) && ctx.stackEmpty()
                && !gameData.isRestricted(playerId, PlayerRestriction.Kind.PLAY_LANDS)
                && !castingPermissionService.isLandPlayFromHandRestricted(gameData, playerId)
                && !castingPermissionService.isLandPlayRestricted(gameData, playerId)
                && !castingPermissionService.isLandPlayForbiddenByChosenName(gameData, card)
                && !castingPermissionService.isCardPlayRestrictedInHand(gameData, playerId, card)
                && canPayLandPlayCost(gameData, card, pool);
        boolean spellPlayable = isPlayableAsSpell(gameData, playerId, card, pool, extraConvokeMana, additionalGenericCost, ctx);

        // The 601.2c/601.2b/205.4e filters below never apply to land plays
        if (card.hasType(CardType.LAND)) {
            return landPlayable || spellPlayable;
        }
        if (!spellPlayable) {
            return false;
        }

        // MTG rule 601.2c: a spell can't be cast unless a legal set of targets can be chosen for it.
        // Spells whose declared targets are all optional ("up to one/N target …") can always be
        // cast by choosing zero targets, even if no legal target exists (e.g. Stress Dream).
        List<CardEffect> targetingSpellEffects = EffectResolution.resolveEffects(
                card.getCastingCostsAndSpellEffects(), false, null);
        boolean needsSpellCastTarget = EffectResolution.needsSpellCastTarget(
                targetingSpellEffects, card.isAuraThatRequiresAttachment(), card.isEnchantPlayer());
        Integer maxXValue = maxAnnounceableX(gameData, card, pool);
        if (!targetsAlreadyDeclared
                && card.getFlashCastTargetPredicate() != null
                && !castingPermissionService.sorceryTimingAvailable(gameData, playerId)
                && !hasValidFlashCastTarget(gameData, card, playerId, maxXValue)) {
            return false;
        }
        boolean externalXCanBeZero = maxXValue == null
                && card.hasXScaledTargets()
                && card.getEffectiveMinTargets(0) == 0;
        List<CardEffect> expandedTargetingEffects = EffectResolution.expandConditionalTargetingEffects(
                targetingSpellEffects);
        List<CardEffect> declaredTargetEffects = expandedTargetingEffects.stream()
                .filter(effect -> effect.targetSpec().declaredTarget() != null)
                .toList();
        boolean allEffectTargetsOptional = !declaredTargetEffects.isEmpty()
                && declaredTargetEffects.stream()
                        .allMatch(effect -> effect instanceof TargetedGraveyardCardsEffect targetCards
                        && !targetCards.targetPlayer()
                        || effect instanceof IndependentlyTargetedGraveyardCardsEffect
                        && effect.hasOptionalTarget()
                        || effect instanceof ReturnCardFromGraveyardEffect returnEffect
                        && returnEffect.upTo()
                        || effect instanceof ReturnTargetCardsFromGraveyardToBattlefieldEffect returnEffect
                        && (returnEffect.xScaled() || returnEffect.minTargets() == 0)
                        || effect instanceof DealDividedDamageEffect dividedDamage
                        && dividedDamage.maxTargets() == 0);
        boolean allTargetsOptional = allEffectTargetsOptional || !card.getTargetGroups().isEmpty()
                && (card.getMinTargets() == 0
                || maxXValue != null && card.getEffectiveMinTargets(maxXValue) == 0
                || externalXCanBeZero);
        if (!targetsAlreadyDeclared && !allTargetsOptional && needsSpellCastTarget) {
            boolean hasValidTarget = validTargetService.hasValidTargetsForSpell(
                    gameData, card, playerId, maxXValue);
            if (!hasValidTarget && canAffordKickerCost(gameData, playerId, card, pool, additionalGenericCost)) {
                int kickerXValue = maxXValue != null ? maxXValue : 0;
                hasValidTarget = card.getEffectiveMinTargets(kickerXValue, true) == 0
                        || validTargetService.hasValidTargetsForSpell(
                        gameData, card, playerId, maxXValue, true);
            }
            if (!hasValidTarget) {
                return false;
            }
        }

        // MTG rule 601.2b: can't cast if additional cost requiring N graveyard cards can't be paid
        ExileCardsFromGraveyardCost exileCost = card.getCastingCosts().stream()
                .filter(ExileCardsFromGraveyardCost.class::isInstance)
                .map(ExileCardsFromGraveyardCost.class::cast)
                .filter(ExileCardsFromGraveyardCost::exactFromYourGraveyard)
                .findFirst().orElse(null);
        if (exileCost != null && !exileCost.onlyFromGraveyard()) {
            List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
            long matchingCount = graveyard.stream()
                    .filter(c -> (exileCost.requiredType() == null || c.hasType(exileCost.requiredType()))
                            && (exileCost.predicate() == null
                            || predicateEvaluationService.matchesCardPredicate(c, exileCost.predicate(), null, gameData)))
                    .count();
            if (matchingCount < exileCost.count()) {
                return false;
            }
        }

        // "Exile N cards from your graveyard or pay {m}": the mana alternative is checked against this pool.
        AnyOfCost exileOrPayCost = card.getCastingCosts().stream()
                .filter(AnyOfCost.class::isInstance).map(AnyOfCost.class::cast)
                .filter(cost -> cost.alternatives().stream().anyMatch(alternative ->
                        alternative instanceof ExileCardsFromGraveyardCost exile && exile.exactFromYourGraveyard())
                        && cost.alternatives().stream().anyMatch(PayManaCost.class::isInstance))
                .findFirst().orElse(null);
        if (exileOrPayCost != null) {
            ExileCardsFromGraveyardCost exileAlternative = exileOrPayCost.alternatives().stream()
                    .filter(ExileCardsFromGraveyardCost.class::isInstance)
                    .map(ExileCardsFromGraveyardCost.class::cast)
                    .filter(ExileCardsFromGraveyardCost::exactFromYourGraveyard).findFirst().orElseThrow();
            PayManaCost manaAlternative = exileOrPayCost.alternatives().stream()
                    .filter(PayManaCost.class::isInstance).map(PayManaCost.class::cast).findFirst().orElseThrow();
            List<Card> graveyard = gameData.playerGraveyards.getOrDefault(playerId, List.of());
            long matchingCount = graveyard.stream()
                    .filter(c -> (exileAlternative.requiredType() == null || c.hasType(exileAlternative.requiredType()))
                            && (exileAlternative.predicate() == null
                            || predicateEvaluationService.matchesCardPredicate(c, exileAlternative.predicate(), null, gameData)))
                    .count();
            if (matchingCount < exileAlternative.count()
                    && !castingCostService.canPayManaAlternative(gameData, playerId, card, manaAlternative, pool)) {
                return false;
            }
        }

        // MTG rule 601.2c: "two target creature cards in your graveyard" can't be cast without two there to target.
        CardSubject.TargetGraveyardCards graveyardTargets = EffectResolution.targetGraveyardCards(targetingSpellEffects);
        if (graveyardTargets != null && graveyardTargets.minTargets() > 0
                && !validTargetService.hasRequiredGraveyardCardTargets(gameData, card, targetingSpellEffects, playerId)) {
            return false;
        }

        // CR 205.4e: can't cast a legendary sorcery unless you control a legendary creature or planeswalker
        if (gameData.supertypesOf(card).contains(CardSupertype.LEGENDARY)
                && card.hasType(CardType.SORCERY)
                && !castingPermissionService.controlsLegendaryCreatureOrPlaneswalker(gameData, playerId)) {
            return false;
        }

        return true;
    }

    private boolean canPayLandPlayCost(GameData gameData, Card card, ManaPool pool) {
        ManaCost cost = gameData.manaCostOf(card);
        return cost == null || cost.canPay(pool);
    }

    /**
     * The largest X this player could announce for an {@code {X}} spell paid from {@code pool}. X is
     * announced in CR 601.2b, before targets are chosen in CR 601.2c, so a target filter that reads X
     * (Killing Glare's "creature with power X or less") has to be evaluated at that maximum —
     * evaluating it at X = 0 would report a castable spell as unplayable. Returns {@code null} for
     * spells with no {@code {X}} in their cost, which leaves the filter at its X = 0 default.
     *
     * <p>Cast-cost modifiers are ignored here, which can only make the pre-check more permissive;
     * cast-time validation still enforces the real X.</p>
     */
    private Integer maxAnnounceableX(GameData gameData, Card card, ManaPool pool) {
        ManaCost cost = gameData.manaCostOf(card);
        return cost != null && cost.hasX() ? cost.calculateMaxX(pool) : null;
    }

    private boolean hasValidFlashCastTarget(GameData gameData, Card card, UUID playerId, Integer maxXValue) {
        ValidTargetsResponse validTargets = validTargetService.computeValidTargetsForSpell(
                gameData, card, playerId, List.of(), maxXValue);
        if (validTargets == null) {
            return false;
        }
        return validTargets.validPermanentIds().stream()
                .map(permanentId -> gameQueryService.findPermanentById(gameData, permanentId))
                .filter(Objects::nonNull)
                .anyMatch(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, card.getFlashCastTargetPredicate()));
    }

    private boolean canAffordKickerCost(GameData gameData, UUID playerId, Card card,
                                        ManaPool pool, int additionalGenericCost) {
        KickerEffect kicker = gameData.kickerOf(card);
        if (kicker == null) {
            return false;
        }
        if (kicker.hasLifeCost()
                && (!gameQueryService.canPayLifeForCosts(gameData, playerId)
                || gameData.getLife(playerId) < kicker.lifeCost().fixedAmount())) {
            return false;
        }
        if (kicker.hasSacrificeCost()
                && gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> gameQueryService.canChooseToSacrificeForCosts(gameData, permanent))
                .noneMatch(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, kicker.sacrificePredicate()))) {
            return false;
        }
        if (kicker.hasReturnCost()
                && gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                .noneMatch(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                        gameData, permanent, kicker.returnPredicate()))) {
            return false;
        }
        if (kicker.hasForageCost()
                && !additionalSpellCostService.canPayForageCost(
                gameData, playerId, card, kicker.forageCost())) {
            return false;
        }
        if (!kicker.hasManaCost()) {
            return true;
        }
        String ownManaCost = gameData.baseManaCostOf(card);
        if (ownManaCost == null) {
            return false;
        }

        ManaPool paymentPool = pool;
        boolean hasKickedOrInstantSorceryMana = pool.getKickedOrInstantSorceryOnlyManaTotal() > 0;
        if ((isColoredSpellWithoutX(gameData, card) && pool.getColoredSpellWithoutXOnlyColorless() > 0)
                || hasKickedOrInstantSorceryMana) {
            paymentPool = new ManaPool(pool);
            if (isColoredSpellWithoutX(gameData, card) && pool.getColoredSpellWithoutXOnlyColorless() > 0) {
                paymentPool.promoteColoredSpellWithoutXOnlyMana();
            }
            if (hasKickedOrInstantSorceryMana) {
                paymentPool.setKickedOrInstantSorceryOnlyManaUsableForInstantSorcery(false);
                paymentPool.setKickedOrInstantSorceryOnlyManaUsableForKickedSpell(true);
            }
        }
        if (isSeanceBoardSpell(gameData, playerId, card)
                && paymentPool.getInstantSorceryOrSubtypeSpellOnlyManaTotal(SEANCE_BOARD_SUBTYPES) > 0) {
            if (paymentPool == pool) {
                paymentPool = new ManaPool(pool);
            }
            paymentPool.promoteInstantSorceryOrSubtypeSpellOnlyMana(SEANCE_BOARD_SUBTYPES);
        }

        String combinedManaCost = ownManaCost + kicker.cost();
        if (additionalGenericCost > 0) {
            combinedManaCost += "{" + additionalGenericCost + "}";
        }
        ManaCost totalCost = new ManaCost(combinedManaCost)
                .increasedBy(gameData.perpetualManaCostIncreases.get(card.getId()));
        if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
            totalCost = totalCost.withBlackManaAsPhyrexian();
        }
        int kickerXValue = totalCost.hasX() ? totalCost.calculateMaxX(paymentPool) : 0;
        if (kicker.xUsesEachColorAtMostOnce() && kicker.hasXColorRestriction() && totalCost.hasX()) {
            int maxByColor = totalCost.calculateMaxX(paymentPool, kicker.xColorRestrictions(), 0);
            int maxDistinct = 0;
            for (ManaColor color : kicker.xColorRestrictions()) {
                if (paymentPool.get(color) > 0) {
                    maxDistinct++;
                }
            }
            kickerXValue = Math.min(maxByColor, maxDistinct);
        }
        boolean isArtifact = card.hasType(CardType.ARTIFACT);
        boolean powerstoneContext = isArtifact && paymentPool.getPowerstoneOnlyColorless() > 0;
        boolean isMyr = gameQueryService.cardHasSubtype(card, CardSubtype.MYR, gameData, playerId);
        boolean hasRestrictedRedContext = isArtifact || card.hasType(CardType.CREATURE);
        boolean kickedOnlyGreen = paymentPool.getKickedOnlyManaTotal() > 0;
        boolean instantSorceryOnlyColorless = (card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY))
                && (pool.getInstantSorceryOnlyColorless() > 0 || pool.getInstantSorceryOnlyColoredTotal() > 0);
        Set<CardSubtype> subtypeCreatureContext = card.hasType(CardType.CREATURE)
                ? gameQueryService.getCardSubtypes(card, gameData, playerId) : Set.of();
        Set<CardSubtype> subtypeOrLegendaryCreatureContext = card.hasType(CardType.CREATURE)
                ? (gameData.supertypesOf(card).contains(CardSupertype.LEGENDARY)
                || card.hasKeyword(Keyword.CHANGELING))
                ? EnumSet.allOf(CardSubtype.class) : subtypeCreatureContext
                : Set.of();
        Set<CardSubtype> subtypeSpellOrAbilityContext = new HashSet<>(
                gameQueryService.getCardSubtypes(card, gameData, playerId));
        if (subtypeSpellOrAbilityContext.contains(CardSubtype.ASSASSIN)
                || card.hasKeyword(Keyword.FREERUNNING)) {
            subtypeSpellOrAbilityContext.add(CardSubtype.ASSASSIN_OR_FREERUNNING);
        }
        if (subtypeSpellOrAbilityContext.contains(CardSubtype.ASSASSIN)
                || subtypeSpellOrAbilityContext.contains(CardSubtype.MERCENARY)
                || subtypeSpellOrAbilityContext.contains(CardSubtype.PIRATE)
                || subtypeSpellOrAbilityContext.contains(CardSubtype.ROGUE)
                || subtypeSpellOrAbilityContext.contains(CardSubtype.WARLOCK)) {
            subtypeSpellOrAbilityContext.add(CardSubtype.OUTLAW);
        }
        Set<CardSubtype> subtypeSpellOnlyContext = new HashSet<>(subtypeSpellOrAbilityContext);
        if (!gameQueryService.getEffectiveCardColors(gameData, card).isEmpty()) {
            subtypeSpellOrAbilityContext.remove(CardSubtype.ELDRAZI);
        }
        Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext =
                new HashSet<>();
        if (card.hasType(CardType.PLANESWALKER)) {
            subtypeOrPlaneswalkerSpellContext.add(new ManaRestriction.SubtypeOrPlaneswalkerSpells());
        }
        if (subtypeSpellOrAbilityContext.contains(CardSubtype.ELEMENTAL)
                || (card.hasType(CardType.PLANESWALKER)
                && subtypeSpellOrAbilityContext.contains(CardSubtype.CHANDRA))) {
            subtypeOrPlaneswalkerSpellContext.add(new ManaRestriction.SubtypeOrPlaneswalkerSpells(
                    CardSubtype.ELEMENTAL, CardSubtype.CHANDRA));
        }
        if (subtypeSpellOrAbilityContext.contains(CardSubtype.AURA)
                || subtypeSpellOrAbilityContext.contains(CardSubtype.EQUIPMENT)) {
            subtypeOrPlaneswalkerSpellContext.add(ManaRestriction.SubtypeOrPlaneswalkerSpells.auraOrEquipmentSpells());
        }
        Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext = subtypeCreatureContext;
        boolean creatureSpellOnly = card.hasType(CardType.CREATURE);
        boolean legendarySpellOnly = gameData.supertypesOf(card).contains(CardSupertype.LEGENDARY);
        boolean manaValueAtLeastFour = gameData.manaValueOf(card) >= 4;
        boolean colorlessSpellOrPermanentAbilityContext = gameQueryService.getEffectiveCardColors(gameData, card).isEmpty();
        if (!subtypeOrLegendaryCreatureContext.isEmpty()
                && paymentPool.getSubtypeOrLegendaryCreatureManaTotal(subtypeOrLegendaryCreatureContext) > 0) {
            ManaPool promoted = new ManaPool(paymentPool);
            for (ManaColor color : ManaColor.values()) {
                promoted.add(color, paymentPool.getSubtypeOrLegendaryCreatureManaForColor(
                        subtypeOrLegendaryCreatureContext, color));
            }
            paymentPool = promoted;
        }
        if (card.hasKeyword(Keyword.DEVOID) && pool.getDevoidSpellOnlyManaTotal() > 0) {
            if (paymentPool == pool) {
                paymentPool = new ManaPool(pool);
            }
            for (ManaColor color : ManaColor.values()) {
                paymentPool.add(color, pool.getDevoidSpellOnlyMana(color));
            }
        }
        boolean hasRestricted = isArtifact || isMyr || hasRestrictedRedContext || kickedOnlyGreen
                || instantSorceryOnlyColorless || creatureSpellOnly || legendarySpellOnly || manaValueAtLeastFour
                || !subtypeCreatureContext.isEmpty() || !subtypeSpellOrAbilityContext.isEmpty()
                || !subtypeSpellOnlyContext.isEmpty()
                || !subtypeOrPlaneswalkerSpellContext.isEmpty()
                || !subtypeCreatureSourceSpellOrAbilityContext.isEmpty()
                || !subtypeOrLegendaryCreatureContext.isEmpty()
                || powerstoneContext || colorlessSpellOrPermanentAbilityContext;
        return hasRestricted
                ? totalCost.canPay(paymentPool, kickerXValue, isArtifact, isMyr, hasRestrictedRedContext, kickedOnlyGreen,
                instantSorceryOnlyColorless, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnly, false, legendarySpellOnly, manaValueAtLeastFour,
                subtypeOrPlaneswalkerSpellContext, subtypeCreatureSourceSpellOrAbilityContext, powerstoneContext,
                subtypeSpellOnlyContext, colorlessSpellOrPermanentAbilityContext)
                : totalCost.canPay(pool, kickerXValue);
    }

    /**
     * The mana costs this card could actually be cast for. Normally just its printed cost; a modal
     * spell whose modes declare their own totals (a split card with fuse — CR 709.3, CR 702.102c)
     * adds one candidate per mode that isn't a forbidden name's half, and keeps the printed cost only when
     * some such mode declares none.
     */
    private static List<ManaCost> castableCosts(GameData gameData, Card card, Set<String> forbiddenCardNames) {
        String baseManaCost = gameData.baseManaCostOf(card);
        ManaCost printed = baseManaCost == null ? null : new ManaCost(baseManaCost);
        ChooseOneEffect modal = card.getSpellEffects().stream()
                .filter(ChooseOneEffect::isCastersModal)
                .map(ChooseOneEffect.class::cast)
                .findFirst().orElse(null);
        if (modal == null || modal.options().stream().allMatch(o -> o.manaCost() == null)) {
            return List.of(printed);
        }
        List<ManaCost> costs = new ArrayList<>();
        boolean anyUsesPrintedCost = false;
        for (int mode = 0; mode < modal.options().size(); mode++) {
            if (CastingPermissionService.isSplitModeForbiddenByName(card, forbiddenCardNames, mode)) {
                continue;
            }
            ChooseOneEffect.ChooseOneOption option = modal.options().get(mode);
            if (option.manaCost() == null) {
                anyUsesPrintedCost = true;
            } else {
                costs.add(new ManaCost(option.manaCost()));
            }
        }
        if (anyUsesPrintedCost) {
            costs.add(printed);
        }
        return costs;
    }

    private boolean isPlayableAsSpell(GameData gameData, UUID playerId, Card card, ManaPool pool,
                                      int extraConvokeMana, int additionalGenericCost, SpellPlayabilityContext ctx) {
        if (card.isCastOnlyFromGraveyard()) {
            return false;
        }
        if (!playerId.equals(gameData.commandCastPlayerId) && castingPermissionService.isSpellCastingFromHandRestricted(gameData, playerId)) {
            return false;
        }
        if (gameData.baseManaCostOf(card) == null) {
            // Card with no mana cost but has alternate cost (e.g. some future cards)
            return (castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, card)
                    || castingCostService.canPayAlternateHandCast(gameData, playerId, card, pool)
                    || castingCostService.canPayHandDiscardAlternativeCost(gameData, playerId, card, pool)
                    || castingCostService.canPayCollectEvidenceAlternativeCost(gameData, playerId, card)
                    || castingCostService.canPayGrantedWebSlingingCost(
                            gameData, playerId, card, pool, additionalGenericCost))
                    && castingPermissionService.canCastWithTiming(gameData, playerId, card,
                            ctx.isActivePlayer(), ctx.isMainPhase(), ctx.stackEmpty())
                    && !castingPermissionService.isSpellLimitReached(gameData, playerId, card)
                    && !ctx.cantCastDueToAttack();
        }
        if (castingPermissionService.isSpellLimitReached(gameData, playerId, card)
                || ctx.cantCastDueToAttack()) {
            return false;
        }
        if (castingPermissionService.isSpellRestricted(gameData, playerId, card, ctx.restrictedSpellTypes(), ctx.forbiddenCardNames())) {
            return false;
        }
        if (castingPermissionService.isNoncreatureSpellCastRestricted(gameData, playerId, card)) {
            return false;
        }
        if (castingPermissionService.isSpellRestrictedByResolvedFilter(gameData, playerId, card)) {
            return false;
        }
        if (castingPermissionService.isAdditionalNonartifactSpellRestricted(gameData, playerId, card)) {
            return false;
        }
        if (!castingPermissionService.canCastWithTiming(gameData, playerId, card,
                ctx.isActivePlayer(), ctx.isMainPhase(), ctx.stackEmpty())) {
            return false;
        }
        if (!castingPermissionService.canCastWithSpellTimingRestriction(gameData, playerId, card)) {
            return false;
        }
        if (!castingPermissionService.canCastWithCastCondition(gameData, playerId, card)) {
            return false;
        }

        // Alternative zero cost (e.g. Rooftop Storm for Zombie creature spells)
        if (castingCostService.hasAlternativeZeroCostFromBattlefield(gameData, playerId, card)) {
            return true;
        }

        if (castingCostService.canPayCollectEvidenceAlternativeCost(gameData, playerId, card)) {
            return true;
        }

        if (castingCostService.canPayHandDiscardAlternativeCost(gameData, playerId, card, pool)) {
            return true;
        }

        // A split card with fuse offers several mutually exclusive costs (each half, plus the fused
        // total) — it is castable if any one of them is payable, so every candidate is tried below.
        List<ManaCost> candidateCosts = castableCosts(gameData, card, ctx.forbiddenCardNames());
        boolean collectEvidenceCostPaid = castingCostService.canPayCollectEvidenceCost(gameData, playerId, card);
        // The chosen targets' changes count toward a minimum total cost, as the cast prices them (CR 601.2f), and so
        // does the card's own "as though it had flash if you pay {N} more" when it is what lets it be cast now; a cast
        // in progress through it already prices it ({@code GameData#flashSurchargeCardId}).
        int changeOutsideModifiers = additionalGenericCost
                + (card.getId().equals(gameData.flashSurchargeCardId) ? 0
                : castingPermissionService.flashSurcharge(gameData, playerId, card));
        if (castingCostService.hasTargetBasedCostIncrease(card)) {
            ValidTargetsResponse validTargets = validTargetService.computeValidTargetsForSpell(
                    gameData, card, playerId, List.of());
            if (validTargets != null) {
                changeOutsideModifiers += castingCostService.getMinimumTargetBasedCostIncrease(
                        gameData, playerId, card, targetCandidates(validTargets));
            }
        }
        if (castingCostService.hasPerTargetCastCostIncrease(gameData, playerId)) {
            ValidTargetsResponse validTargets = validTargetService.computeValidTargetsForSpell(
                    gameData, card, playerId, List.of());
            if (validTargets != null) {
                changeOutsideModifiers += castingCostService.getMinimumPerTargetCastCostIncrease(
                        gameData, playerId, validTargets.minTargets());
            }
        }
        int additionalCost = castingCostService.getTotalCostChange(gameData, playerId, card, ctx.costSnapshot(), 0,
                collectEvidenceCostPaid, null, changeOutsideModifiers);
        int permanentCostChangeOutsideModifiers = changeOutsideModifiers;
        int delveReduction = castingCostService.maximumDelveReduction(
                gameData, playerId, card, 0, additionalCost);
        int effectiveAdditionalCost = additionalCost - delveReduction;
        ManaPool paymentPool = pool;
        if (isColoredSpellWithoutX(gameData, card) && pool.getColoredSpellWithoutXOnlyColorless() > 0) {
            paymentPool = new ManaPool(pool);
            paymentPool.promoteColoredSpellWithoutXOnlyMana();
        }
        if (isSeanceBoardSpell(gameData, playerId, card)
                && paymentPool.getInstantSorceryOrSubtypeSpellOnlyManaTotal(SEANCE_BOARD_SUBTYPES) > 0) {
            if (paymentPool == pool) {
                paymentPool = new ManaPool(pool);
            }
            paymentPool.promoteInstantSorceryOrSubtypeSpellOnlyMana(SEANCE_BOARD_SUBTYPES);
        }
        if (!gameData.startingDeckCardIds.getOrDefault(playerId, Set.of()).contains(card.getId())
                && paymentPool.getOutsideStartingDeckSpellOnlyManaTotal() > 0) {
            if (paymentPool == pool) {
                paymentPool = pool instanceof VirtualManaPool virtual
                        ? new VirtualManaPool(virtual) : new ManaPool(pool);
            }
            paymentPool.promoteOutsideStartingDeckSpellOnlyMana();
        }
        ManaPool initialPaymentPool = paymentPool;
        List<UUID> coloredReductionTargets = List.of();
        if (ctx.costSnapshot().containsEffect(
                ReduceColoredCastCostForFirstSpellTargetingCreatureEachTurnEffect.class)) {
            ValidTargetsResponse validTargets = validTargetService.computeValidTargetsForSpell(
                    gameData, card, playerId, List.of());
            if (validTargets != null) {
                coloredReductionTargets = validTargets.validPermanentIds();
            }
        }
        final List<UUID> possibleColoredReductionTargets = coloredReductionTargets;
        // Vizier of the Menagerie: eligible spells can be paid with mana of any type.
        if (!card.isRequiresNoMana()
                && castingPermissionService.canSpendAnyManaTypeToCast(gameData, playerId, card)
                && candidateCosts.stream()
                .map(c -> castingCostService.applyColoredManaCostReductions(
                        gameData, playerId, card, c, ctx.costSnapshot(), false, possibleColoredReductionTargets))
                .anyMatch(c -> c.canPayAsGeneric(initialPaymentPool, 0, effectiveAdditionalCost)
                        && canPayWaterbendCost(gameData, playerId, card, initialPaymentPool, c, effectiveAdditionalCost))) {
            return true;
        }
        boolean isArtifact = card.hasType(CardType.ARTIFACT);
        boolean powerstoneContext = isArtifact && pool.getPowerstoneOnlyColorless() > 0;
        boolean isMyr = gameQueryService.cardHasSubtype(card, CardSubtype.MYR, gameData, playerId);
        boolean hasRestrictedRedContext = isArtifact
                || card.hasType(CardType.CREATURE);
        boolean hasKicker = gameData.kickerOf(card) != null;
        boolean kickedOnlyGreen = hasKicker && pool.getKickedOnlyManaTotal() > 0;
        boolean instantSorceryOnlyColorless = (card.hasType(CardType.INSTANT) || card.hasType(CardType.SORCERY))
                && (pool.getInstantSorceryOnlyColorless() > 0 || pool.getInstantSorceryOnlyColoredTotal() > 0);
        Set<CardSubtype> subtypeCreatureContext = card.hasType(CardType.CREATURE) ? gameQueryService.getCardSubtypes(card, gameData, playerId) : Set.of();
        Set<CardSubtype> subtypeOrLegendaryCreatureContext = card.hasType(CardType.CREATURE)
                ? (gameData.supertypesOf(card).contains(CardSupertype.LEGENDARY)
                || card.hasKeyword(Keyword.CHANGELING))
                ? EnumSet.allOf(CardSubtype.class) : subtypeCreatureContext
                : Set.of();
        // Spell-or-ability restricted mana (e.g. Smokebraider) can pay for any spell of the matching subtype.
        Set<CardSubtype> subtypeSpellOrAbilityContext = new HashSet<>(
                gameQueryService.getCardSubtypes(card, gameData, playerId));
        if (subtypeSpellOrAbilityContext.contains(CardSubtype.ASSASSIN)
                || card.hasKeyword(Keyword.FREERUNNING)) {
            subtypeSpellOrAbilityContext.add(CardSubtype.ASSASSIN_OR_FREERUNNING);
        }
        if (subtypeSpellOrAbilityContext.contains(CardSubtype.ASSASSIN)
                || subtypeSpellOrAbilityContext.contains(CardSubtype.MERCENARY)
                || subtypeSpellOrAbilityContext.contains(CardSubtype.PIRATE)
                || subtypeSpellOrAbilityContext.contains(CardSubtype.ROGUE)
                || subtypeSpellOrAbilityContext.contains(CardSubtype.WARLOCK)) {
            subtypeSpellOrAbilityContext.add(CardSubtype.OUTLAW);
        }
        Set<CardSubtype> subtypeSpellOnlyContext = new HashSet<>(subtypeSpellOrAbilityContext);
        if (!gameQueryService.getEffectiveCardColors(gameData, card).isEmpty()) {
            subtypeSpellOrAbilityContext.remove(CardSubtype.ELDRAZI);
        }
        Set<ManaRestriction.SubtypeOrPlaneswalkerSpells> subtypeOrPlaneswalkerSpellContext =
                new HashSet<>();
        if (card.hasType(CardType.PLANESWALKER)) {
            subtypeOrPlaneswalkerSpellContext.add(new ManaRestriction.SubtypeOrPlaneswalkerSpells());
        }
        if (subtypeSpellOrAbilityContext.contains(CardSubtype.ELEMENTAL)
                || (card.hasType(CardType.PLANESWALKER)
                && subtypeSpellOrAbilityContext.contains(CardSubtype.CHANDRA))) {
            subtypeOrPlaneswalkerSpellContext.add(new ManaRestriction.SubtypeOrPlaneswalkerSpells(
                    CardSubtype.ELEMENTAL, CardSubtype.CHANDRA));
        }
        if (subtypeSpellOrAbilityContext.contains(CardSubtype.AURA)
                || subtypeSpellOrAbilityContext.contains(CardSubtype.EQUIPMENT)) {
            subtypeOrPlaneswalkerSpellContext.add(ManaRestriction.SubtypeOrPlaneswalkerSpells.auraOrEquipmentSpells());
        }
        Set<CardSubtype> subtypeCreatureSourceSpellOrAbilityContext = subtypeCreatureContext;
        // Creature-spell-only mana (e.g. Ancient Ziggurat) can pay for any creature spell.
        boolean creatureSpellOnly = card.hasType(CardType.CREATURE);
        // Legendary-spell-only mana (Untaidake, the Cloud Keeper) can pay for any legendary spell.
        boolean legendarySpellOnly = gameData.supertypesOf(card).contains(CardSupertype.LEGENDARY);
        boolean manaValueAtLeastFour = gameData.manaValueOf(card) >= 4;
        boolean colorlessSpellOrPermanentAbilityContext = gameQueryService.getEffectiveCardColors(gameData, card).isEmpty();
        if (!subtypeOrLegendaryCreatureContext.isEmpty()
                && paymentPool.getSubtypeOrLegendaryCreatureManaTotal(subtypeOrLegendaryCreatureContext) > 0) {
            ManaPool promoted = new ManaPool(paymentPool);
            for (ManaColor color : ManaColor.values()) {
                promoted.add(color, paymentPool.getSubtypeOrLegendaryCreatureManaForColor(
                        subtypeOrLegendaryCreatureContext, color));
            }
            paymentPool = promoted;
        }
        if (card.hasKeyword(Keyword.DEVOID) && pool.getDevoidSpellOnlyManaTotal() > 0) {
            if (paymentPool == pool) {
                paymentPool = new ManaPool(pool);
            }
            for (ManaColor color : ManaColor.values()) {
                paymentPool.add(color, pool.getDevoidSpellOnlyMana(color));
            }
        }
        boolean hasRestricted = isArtifact || isMyr || hasRestrictedRedContext || kickedOnlyGreen || instantSorceryOnlyColorless || creatureSpellOnly || legendarySpellOnly || manaValueAtLeastFour
                || !subtypeCreatureContext.isEmpty() || !subtypeSpellOrAbilityContext.isEmpty()
                || !subtypeSpellOnlyContext.isEmpty()
                || !subtypeOrPlaneswalkerSpellContext.isEmpty()
                || !subtypeCreatureSourceSpellOrAbilityContext.isEmpty()
                || !subtypeOrLegendaryCreatureContext.isEmpty() || powerstoneContext
                || colorlessSpellOrPermanentAbilityContext;
        for (ManaCost cost : candidateCosts) {
            cost = castingCostService.applyColoredManaCostReductions(
                    gameData, playerId, card, cost, ctx.costSnapshot(), false, possibleColoredReductionTargets);
            if (gameQueryService.canPayBlackManaWithLife(gameData, playerId)) {
                cost = cost.withBlackManaAsPhyrexian();
            }
            boolean canAfford = !card.isRequiresNoMana() && (hasRestricted
                    ? cost.canPayWithAdditionalGenericCost(paymentPool, 0, effectiveAdditionalCost,
                    isArtifact, isMyr, hasRestrictedRedContext, kickedOnlyGreen,
                instantSorceryOnlyColorless, subtypeCreatureContext, subtypeSpellOrAbilityContext,
                creatureSpellOnly, false, legendarySpellOnly, manaValueAtLeastFour,
                    subtypeOrPlaneswalkerSpellContext, subtypeCreatureSourceSpellOrAbilityContext,
                    powerstoneContext, subtypeSpellOnlyContext, colorlessSpellOrPermanentAbilityContext)
                    : cost.canPayWithAdditionalGenericCost(paymentPool, 0, effectiveAdditionalCost));
            if (canAfford && card.isRequiresCreatureMana()) {
                canAfford = cost.canPayCreatureOnly(pool, effectiveAdditionalCost);
            }
            if (canAfford && card.isRequiresBasicLandMana()) {
                canAfford = cost.canPayBasicLandOnly(pool, 0, effectiveAdditionalCost);
            }
            if (canAfford && canPayWaterbendCost(
                    gameData, playerId, card, paymentPool, cost, effectiveAdditionalCost)) {
                return true;
            }
        }
        ManaCost cost = gameData.manaCostOf(card);

        if (card.isRequiresNoMana()) {
            boolean hasConvoke = card.hasKeyword(Keyword.CONVOKE)
                    || hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.CONVOKE, Zone.HAND);
            if (!hasConvoke) {
                return false;
            }
            List<ManaColor> contributions = availableConvokeContributions(
                    gameData, ctx.battlefield(), extraConvokeMana);
            return cost != null
                    && !contributions.isEmpty()
                    && cost.canPayWithConvoke(new ManaPool(), effectiveAdditionalCost, contributions);
        }

        if (card.getKeywords().contains(Keyword.CONVOKE)
                || hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.CONVOKE, Zone.HAND)) {
            List<Set<ManaColor>> convokeColors = new ArrayList<>();
            if (ctx.battlefield() != null) {
                for (Permanent perm : ctx.battlefield()) {
                    if (gameQueryService.isCreature(gameData, perm) && !perm.isTapped()
                            && !perm.isTapRestrictedUnlessAttacking()
                            && !gameQueryService.cantBeChosen(gameData, perm)) {
                        convokeColors.add(gameQueryService.getEffectiveColors(gameData, perm).stream()
                                .map(color -> ManaColor.fromCode(color.getCode()))
                                .filter(Objects::nonNull).collect(java.util.stream.Collectors.toSet()));
                    }
                }
            }
            if (com.github.laxika.magicalvibes.service.cast.ConvokePaymentSupport.choose(
                    cost, paymentPool, effectiveAdditionalCost, convokeColors) != null) {
                return true;
            }
        }

        if (card.getKeywords().contains(Keyword.IMPROVISE)
                || hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.IMPROVISE, Zone.HAND)) {
            int untappedArtifactCount = 0;
            if (ctx.battlefield() != null) {
                for (Permanent perm : ctx.battlefield()) {
                    if (gameQueryService.isArtifact(gameData, perm) && !perm.isTapped()
                            && !gameQueryService.cantBeChosen(gameData, perm)) {
                        untappedArtifactCount++;
                    }
                }
            }
            int improviseArtifacts = extraConvokeMana > 0 ? extraConvokeMana : untappedArtifactCount;
            List<ManaColor> contributions = Collections.nCopies(improviseArtifacts, null);
            if (cost.canPayWithConvoke(paymentPool, effectiveAdditionalCost, contributions)) {
                return true;
            }
        }

        // Check if castable with sacrifice-for-cost-reduction (e.g. Torgaar)
        SacrificeCreaturesForCostReductionEffect sacReduce = null;
        for (CardEffect e : card.getStaticEffects()) {
            if (e instanceof SacrificeCreaturesForCostReductionEffect s) { sacReduce = s; break; }
        }
        if (sacReduce != null) {
            int eligiblePermanentCount = 0;
            if (ctx.battlefield() != null) {
                for (Permanent perm : ctx.battlefield()) {
                    if (predicateEvaluationService.matchesPermanentPredicate(
                            gameData, perm, sacReduce.filter())) {
                        eligiblePermanentCount++;
                    }
                }
            }
            int maxReduction = eligiblePermanentCount * sacReduce.reductionPerCreature();
            if (cost.canPay(paymentPool, additionalCost - maxReduction)) {
                return true;
            }
        }

        int counterCostReduction = additionalSpellCostService.maximumRemoveCountersForCostReduction(
                gameData, playerId, card);
        if (counterCostReduction > 0
                && cost.canPay(paymentPool, additionalCost - counterCostReduction)) {
            return true;
        }

        // "This spell costs {N} less to cast if it targets [X]" (Ajani's Response, No One Left Behind, Brush Off) and
        // "spells that target [X] cost {N} less" (Spellwild Ouphe, Strong Back, Infectious Curse, Hinata): some legal
        // target set may make the spell affordable, so the player may start casting it (CR 601.2f).
        if ((castingCostService.hasTargetBasedCastCostReduction(card)
                || castingCostService.hasTargetingSpellCostReduction(gameData, playerId))
                && canAffordWithTargetingReduction(gameData, playerId, card, cost, paymentPool, additionalCost)) {
            return true;
        }

        // Check non-zero alternative cost from battlefield (e.g. Jodah)
        if (castingCostService.findAffordableAlternativeCostSelection(gameData, playerId, card, paymentPool,
                paid -> castingCostService.getTotalCostChange(gameData, playerId, card, ctx.costSnapshot(), 0,
                        collectEvidenceCostPaid, paid, permanentCostChangeOutsideModifiers), Zone.HAND) != null) {
            return true;
        }
        if (castingCostService.canPayGrantedWebSlingingCost(
                gameData, playerId, card, paymentPool, additionalGenericCost)) {
            return true;
        }
        if (card.getCastingOption(AdventureCast.class).isPresent()) {
            return false;
        }
        return castingCostService.canPayAlternateHandCast(gameData, playerId, card, pool)
                || canPayHandAlternativeCostWithTargetingReduction(gameData, playerId, card, pool);
    }

    /**
     * Whether a legal target choice makes one of {@code card}'s alternative costs from hand, its bestow cost included,
     * affordable through the battlefield's {@code ModifyCostForTargetingEffect} reductions, which apply to
     * an alternative cost too (CR 118.9d): Killian, Ink Duelist taking {2} off Baleful Mastery's {1}{B} or off a bestow
     * cost. A bestow cast's targets are those of the Aura spell it becomes (CR 702.103b). Casting checks the chosen
     * targets again. The mana is paid from {@code pool}.
     */
    private boolean canPayHandAlternativeCostWithTargetingReduction(GameData gameData, UUID playerId, Card card,
                                                                    ManaPool pool) {
        if (!castingCostService.hasTargetingSpellCostReduction(gameData, playerId)) {
            return false;
        }
        List<HandAlternativeCost> alternativeCosts = gameQueryService.handAlternativeCosts(gameData, playerId, card,
                null).stream().filter(cost -> cost.source() != HandAlternativeCost.Source.BESTOW).toList();
        if (!alternativeCosts.isEmpty() && anyTargetChoice(card, validTargetService.computeValidTargetsForSpell(
                gameData, card, playerId, List.of()), targets -> {
            int reduction = castingCostService.getTargetingSpellCostReduction(gameData, playerId, card, targets);
            return reduction > 0 && alternativeCosts.stream().anyMatch(cost ->
                    castingCostService.canPayHandAlternativeCost(gameData, playerId, card, cost, -reduction, pool));
        })) {
            return true;
        }
        if (card.getCastingOption(BestowCast.class).isEmpty()) {
            return false;
        }
        Card auraSpell = BestowCast.auraSpellCopy(card);
        return anyTargetChoice(auraSpell, validTargetService.computeValidTargetsForSpell(
                gameData, auraSpell, playerId, List.of()), targets -> {
            int reduction = castingCostService.getTargetingSpellCostReduction(gameData, playerId, auraSpell, targets);
            return reduction > 0 && castingCostService.canPayBestowCost(gameData, playerId, card, -reduction, pool);
        });
    }

    /**
     * Whether a legal target choice makes {@code card} affordable through its own
     * {@code ModifyOwnCastCostForTargetingEffect} reductions and the battlefield's {@code ModifyCostForTargetingEffect}
     * reductions: each single legal target, and as many distinct legal targets as the spell may choose (repeating them
     * when it may target one object more than once). The valid-target listing names only the first target group's
     * candidates, so a spell with several targets whose own reduction may come from a later target (Hunter's Mark's
     * "a blue permanent you don't control") also tries each permanent for that reduction; casting checks the chosen
     * targets again.
     */
    private boolean canAffordWithTargetingReduction(GameData gameData, UUID playerId, Card card, ManaCost cost,
                                                    ManaPool paymentPool, int additionalCost) {
        ValidTargetsResponse validTargets = validTargetService.computeValidTargetsForSpell(
                gameData, card, playerId, List.of());
        if (anyTargetChoice(card, validTargets, targets ->
                affordableWithTargets(gameData, playerId, card, cost, paymentPool, additionalCost, targets, true))) {
            return true;
        }
        if (card.getMaxTargets() > 1 && castingCostService.hasTargetBasedCastCostReduction(card)) {
            List<UUID> permanentIds = new ArrayList<>();
            gameData.forEachPermanent((controllerId, permanent) -> permanentIds.add(permanent.getId()));
            for (UUID permanentId : permanentIds) {
                if (affordableWithTargets(gameData, playerId, card, cost, paymentPool, additionalCost,
                        List.of(permanentId), false)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Whether {@code test} holds for some target choice of {@code card}: each single listed legal target, or as many
     * distinct ones as the spell may choose (repeating them when it may target one object more than once).
     */
    private static boolean anyTargetChoice(Card card, ValidTargetsResponse validTargets,
                                           Predicate<List<UUID>> test) {
        List<UUID> candidates = validTargets == null ? List.of() : targetCandidates(validTargets);
        for (UUID candidate : candidates) {
            if (test.test(List.of(candidate))) {
                return true;
            }
        }
        if (candidates.isEmpty()) {
            return false;
        }
        int maximumTargetCount = card.isAllowSharedTargets()
                ? validTargets.maxTargets() : Math.min(validTargets.maxTargets(), candidates.size());
        if (maximumTargetCount <= 1) {
            return false;
        }
        List<UUID> targetSet = new ArrayList<>(maximumTargetCount);
        for (int i = 0; i < maximumTargetCount; i++) {
            targetSet.add(candidates.get(i % candidates.size()));
        }
        return test.test(targetSet);
    }

    /**
     * Whether {@code card} is affordable once its own targeting reductions for {@code targets} apply, and the
     * battlefield's too when {@code withBattlefieldReductions}.
     */
    private boolean affordableWithTargets(GameData gameData, UUID playerId, Card card, ManaCost cost,
                                          ManaPool paymentPool, int additionalCost, List<UUID> targets,
                                          boolean withBattlefieldReductions) {
        int reduction = castingCostService.computeTargetBasedCostReduction(gameData, playerId, card, targets)
                + (withBattlefieldReductions
                ? castingCostService.getTargetingSpellCostReduction(gameData, playerId, card, targets) : 0);
        ManaCost colored = castingCostService.getOwnTargetingColoredReduction(gameData, playerId, card, targets);
        if (reduction <= 0 && colored == null) {
            return false;
        }
        ManaCost reducedCost = colored == null ? cost : cost.reducedBy(colored);
        return reducedCost.canPayWithAdditionalGenericCost(paymentPool, 0, additionalCost - reduction);
    }

    /** Every listed legal target of a spell: permanents, players, graveyard cards and exiled cards. */
    private static List<UUID> targetCandidates(ValidTargetsResponse validTargets) {
        List<UUID> candidates = new ArrayList<>(validTargets.validPermanentIds());
        candidates.addAll(validTargets.validPlayerIds());
        candidates.addAll(validTargets.validGraveyardCardIds());
        candidates.addAll(validTargets.validExiledCardIds());
        return candidates;
    }

    private boolean isColoredSpellWithoutX(GameData gameData, Card card) {
        return !gameQueryService.getEffectiveCardColors(gameData, card).isEmpty()
                && (gameData.manaCostOf(card) == null || !gameData.manaCostOf(card).hasX());
    }

    private List<ManaColor> availableConvokeContributions(GameData gameData, List<Permanent> battlefield,
                                                           int maxSources) {
        List<ManaColor> contributions = new ArrayList<>();
        if (battlefield == null) {
            return contributions;
        }
        for (Permanent permanent : battlefield) {
            if (!gameQueryService.isCreature(gameData, permanent) || permanent.isTapped()
                    || gameQueryService.cantBeChosen(gameData, permanent)) {
                continue;
            }
            Set<CardColor> colors = gameQueryService.getEffectiveColors(gameData, permanent);
            ManaColor contribution = colors == null || colors.isEmpty()
                    ? null
                    : colors.stream()
                    .map(color -> ManaColor.fromCode(color.getCode()))
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElse(null);
            contributions.add(contribution);
            if (maxSources > 0 && contributions.size() >= maxSources) {
                break;
            }
        }
        return contributions;
    }

    private int maximumDelveReductionForGraveyardCast(GameData gameData, UUID playerId, Card card,
                                                       ManaCost cost, int additionalCost) {
        if (castingCostService.maximumDelveReduction(gameData, playerId, card, 0, additionalCost) == 0) {
            return 0;
        }
        int genericDemand = cost.getGenericCost() + additionalCost;
        long availableCards = gameData.playerGraveyards.getOrDefault(playerId, List.of()).stream()
                .filter(graveyardCard -> !graveyardCard.getId().equals(card.getId()))
                .count();
        return Math.min((int) availableCards, Math.max(0, genericDemand));
    }

    /** Checks the mana plus artifact/creature contributions for a spell's Waterbend cost. */
    private boolean canPayWaterbendCost(GameData gameData, UUID playerId, Card card, ManaPool pool,
                                         ManaCost spellCost, int additionalGenericCost) {
        WaterbendCost waterbend = card.getCastingCosts().stream()
                .filter(WaterbendCost.class::isInstance)
                .map(WaterbendCost.class::cast)
                .findFirst()
                .orElse(null);
        if (waterbend == null) {
            return true;
        }
        if (waterbend.optional()) {
            return true;
        }
        int amount = waterbend.effectiveAmount(0);
        int eligibleCount = (int) gameData.playerBattlefields
                .getOrDefault(playerId, List.of()).stream()
                .filter(permanent -> !permanent.isTapped())
                .filter(permanent -> gameQueryService.isArtifact(gameData, permanent)
                        || gameQueryService.isCreature(gameData, permanent))
                .filter(permanent -> !gameQueryService.cantBeChosen(gameData, permanent))
                .count();
        List<ManaColor> contributions = Collections.nCopies(
                Math.min(amount, eligibleCount), null);
        return spellCost.canPayWithConvoke(pool,
                additionalGenericCost + amount, contributions);
    }

    private boolean hasSpellCastingAbilityGrant(GameData gameData, UUID playerId, Card card, Keyword ability) {
        return hasSpellCastingAbilityGrant(gameData, playerId, card, ability, Zone.HAND);
    }

    private boolean hasSpellCastingAbilityGrant(GameData gameData, UUID playerId, Card card,
                                                Keyword ability, Zone sourceZone) {
        return gameQueryService.hasSpellCastingAbilityGrant(gameData, playerId, card, ability, sourceZone);
    }

    public List<Integer> getPlayableGraveyardLandIndices(GameData gameData, UUID playerId) {
        List<Integer> playable = new ArrayList<>();
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()) {
            return playable;
        }

        UUID priorityHolder = gameQueryService.getPriorityPlayerId(gameData);
        if (!playerId.equals(priorityHolder)) {
            return playable;
        }

        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        if (graveyard == null) {
            return playable;
        }

        boolean hasAnyGraveyardLandPermission = gameData.hasGraveyardCardPlayGrantFor(playerId);
        boolean graveyardAbilitiesSuppressed = gameQueryService.graveyardCardsHaveLostAllAbilities(gameData);
        boolean hasMayhemLandPermission = graveyard.stream()
                .anyMatch(card -> card.hasType(CardType.LAND)
                        && !graveyardAbilitiesSuppressed
                        && card.getCastingOption(GraveyardCast.class)
                        .map(option -> castingPermissionService.isGraveyardCastAvailable(gameData, playerId, card, option))
                        .orElse(false));
        boolean hasStaticGraveyardLandPermission = graveyard.stream()
                .flatMap(card -> graveyardLandFaces(card).stream())
                .anyMatch(card -> castingPermissionService.canPlayLandFromGraveyard(gameData, playerId, card));
        if (!hasStaticGraveyardLandPermission && !hasAnyGraveyardLandPermission && !hasMayhemLandPermission) {
            return playable;
        }
        boolean isActivePlayer = playerId.equals(gameData.activePlayerId);
        boolean isMainPhase = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;
        int landsPlayed = gameData.landDropsUsedThisTurn(playerId);
        boolean stackEmpty = gameData.stack.isEmpty();

        if (!isActivePlayer || !isMainPhase || landsPlayed >= gameQueryService.getMaxLandsThisTurn(gameData, playerId) || !stackEmpty
                || gameData.isRestricted(playerId, PlayerRestriction.Kind.PLAY_LANDS)
                || castingPermissionService.isLandPlayRestricted(gameData, playerId)
                || castingPermissionService.isLandPlayFromGraveyardRestricted(gameData, playerId)) {
            return playable;
        }

        for (int i = 0; i < graveyard.size(); i++) {
            Card card = graveyard.get(i);
            boolean hasMayhemPermission = !graveyardAbilitiesSuppressed
                    && card.getCastingOption(GraveyardCast.class)
                    .map(option -> castingPermissionService.isGraveyardCastAvailable(gameData, playerId, card, option))
                    .orElse(false);
            if (graveyardLandFaces(card).stream().anyMatch(face ->
                    !castingPermissionService.isLandPlayForbiddenByChosenName(gameData, face)
                    && (castingPermissionService.canPlayLandFromGraveyard(gameData, playerId, face)
                    || castingPermissionService.hasGraveyardPlayPermission(gameData, face, playerId)
                    || hasMayhemPermission))) {
                playable.add(i);
            }
        }

        return playable;
    }

    private List<Card> graveyardLandFaces(Card card) {
        List<Card> faces = new ArrayList<>();
        if (card.hasType(CardType.LAND)) faces.add(card);
        if (card.isModalDoubleFaced() && card.getBackFaceCard() != null
                && card.getBackFaceCard().hasType(CardType.LAND)) {
            Card backFace = card.createRuntimeCopyWithFace(card.getBackFaceCard());
            backFace.setOwnerId(card.getOwnerId());
            faces.add(backFace);
        }
        return faces;
    }

    public boolean canPlayGraveyardLand(GameData gameData, UUID playerId, Card card, UUID graveyardOwnerId) {
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()) {
            return false;
        }
        if (!playerId.equals(gameQueryService.getPriorityPlayerId(gameData))) {
            return false;
        }
        boolean isActivePlayer = playerId.equals(gameData.activePlayerId);
        boolean isMainPhase = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;
        int landsPlayed = gameData.landDropsUsedThisTurn(playerId);
        if (!isActivePlayer || !isMainPhase || landsPlayed >= gameQueryService.getMaxLandsThisTurn(gameData, playerId)
                || !gameData.stack.isEmpty()
                || gameData.isRestricted(playerId, PlayerRestriction.Kind.PLAY_LANDS)
                || castingPermissionService.isLandPlayRestricted(gameData, playerId)
                || castingPermissionService.isLandPlayFromGraveyardRestricted(gameData, playerId)
                || !card.hasType(CardType.LAND)
                || castingPermissionService.isLandPlayForbiddenByChosenName(gameData, card)) {
            return false;
        }
        boolean hasPermission = castingPermissionService.canPlayLandFromGraveyard(gameData, playerId, card);
        return hasPermission
                || castingPermissionService.hasGraveyardPlayPermissionOtherThanOtherGraveyardGrant(
                gameData, card, playerId)
                || hasOwnMayhemLandPermission(gameData, playerId, card);
    }

    /** Whether the land's own mayhem casting option (discarded this turn) allows playing it from the graveyard. */
    private boolean hasOwnMayhemLandPermission(GameData gameData, UUID playerId, Card card) {
        return card.getCastingOption(GraveyardCast.class)
                .filter(option -> !gameQueryService.graveyardCardsHaveLostAllAbilities(gameData))
                .map(option -> castingPermissionService.isGraveyardCastAvailable(gameData, playerId, card, option))
                .orElse(false);
    }

    public List<Integer> getPlayableFlashbackIndices(GameData gameData, UUID playerId) {
        List<Integer> playable = new ArrayList<>();
        if (gameData.status != GameStatus.RUNNING || gameData.interaction.isAwaitingInput()) {
            return playable;
        }

        UUID priorityHolder = gameQueryService.getPriorityPlayerId(gameData);
        if (!playerId.equals(priorityHolder)) {
            return playable;
        }

        // Ashes of the Abhorrent etc.: players can't cast spells from graveyards
        if (!gameQueryService.canPlayerCastSpellsFromZone(gameData, playerId, Zone.GRAVEYARD)) {
            return playable;
        }

        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        if (graveyard == null) {
            return playable;
        }

        boolean isActivePlayer = playerId.equals(gameData.activePlayerId);
        boolean isMainPhase = gameData.currentStep == TurnStep.PRECOMBAT_MAIN
                || gameData.currentStep == TurnStep.POSTCOMBAT_MAIN;
        boolean stackEmpty = gameData.stack.isEmpty();
        boolean cantCastDueToAttack = castingPermissionService.isPlayerPreventedFromCasting(gameData, playerId);
        boolean graveyardAbilitiesSuppressed = gameQueryService.graveyardCardsHaveLostAllAbilities(gameData);

        // A split card is playable when either half may be cast, each judged by its own characteristics (CR 709.3a).
        for (GraveyardCastCandidate candidate : graveyardCastCandidates(graveyard)) {
            int i = candidate.index();
            Card card = candidate.card();
            Card graveyardCard = graveyard.get(i);
            if (cantCastDueToAttack || playable.contains(i)) {
                continue;
            }
            if (!card.hasType(CardType.LAND)
                    && !gameQueryService.canCastSpellFromZone(gameData, card, Zone.GRAVEYARD, playerId)) {
                continue;
            }

            var flashback = graveyardAbilitiesSuppressed
                    ? Optional.<FlashbackCast>empty()
                    : card.effectiveFlashbackCast();
            if (flashback.isPresent()
                    && !castingPermissionService.canUseFlashback(gameData, playerId, flashback.get())) {
                flashback = Optional.empty();
            }
            if (flashback.isPresent() && castingCostService.grantedFlashbackStandsInForPrinted(
                    gameData, playerId, card, flashback.get())) {
                flashback = Optional.empty();
            }
            var disturb = graveyardAbilitiesSuppressed
                    ? Optional.<DisturbCast>empty()
                    : card.getCastingOption(DisturbCast.class);
            boolean grantedAdventure = flashback.isEmpty()
                    && card.getCastingOption(AdventureCast.class).isPresent()
                    && card.getBackFaceCard() != null
                    && (card.getBackFaceCard().hasType(CardType.SORCERY)
                    || card.getBackFaceCard().hasType(CardType.INSTANT))
                    && (castingPermissionService.hasGrantedGraveyardAdventureCastPermission(
                    gameData, card, playerId)
                    || castingPermissionService.canCastTopInstantOrSorceryFromGraveyard(
                    gameData, playerId, card, card.getBackFaceCard()));
            Card castHalf = flashback.isPresent()
                    ? card.graveyardCastHalf()
                    : grantedAdventure ? card.getBackFaceCard() : card;
            if (grantedAdventure && !gameQueryService.canCastSpellFromZone(
                    gameData, castHalf, Zone.GRAVEYARD, playerId)) {
                continue;
            }
            if (castingPermissionService.isSpellLimitReached(gameData, playerId, castHalf)) {
                continue;
            }
            var harmonize = graveyardAbilitiesSuppressed
                    ? Optional.<HarmonizeCast>empty()
                    : card.getCastingOption(HarmonizeCast.class);
            var graveyardCast = card.getCastingOption(GraveyardCast.class);
            if (graveyardAbilitiesSuppressed) {
                graveyardCast = Optional.empty();
            } else if (graveyardCast.isEmpty()) {
                graveyardCast = castingPermissionService.findMayhemCastOption(gameData, playerId, card);
            }
            boolean isDisturb = disturb.isPresent() && flashback.isEmpty();
            Optional<FlashbackCast> grantedFlashbackOption = flashback.isEmpty() && !isDisturb
                    ? castingPermissionService.findGrantedFlashback(gameData, playerId, card)
                    : Optional.empty();
            boolean grantedHarmonize = harmonize.isEmpty() && flashback.isEmpty() && !isDisturb
                    && !graveyardAbilitiesSuppressed
                    && gameData.hasGrantedCardAbility(card.getId(), GrantedCardAbilityEffect.Ability.HARMONIZE);
            boolean isHarmonize = (harmonize.isPresent() && flashback.isEmpty() && !isDisturb) || grantedHarmonize;
            boolean grantedFlashback = flashback.isEmpty()
                    && (!graveyardAbilitiesSuppressed
                    || gameData.hasFlashbackGrantDespiteLostAbilities(card.getId()))
                    && !isDisturb
                    && !isHarmonize
                    && gameData.hasGrantedCardAbility(card.getId(), GrantedCardAbilityEffect.Ability.FLASHBACK);
            boolean staticFlashback = flashback.isEmpty() && !isDisturb && !isHarmonize && !grantedFlashback
                    && !graveyardAbilitiesSuppressed
                    && grantedFlashbackOption.isPresent();
            boolean grantedGraveyardCardCast = flashback.isEmpty()
                    && !isDisturb
                    && !isHarmonize
                    && !grantedFlashback
                    && !staticFlashback
                    && castingPermissionService.hasGrantedGraveyardCardCastPermission(gameData, card, playerId);
            boolean isGrantedGraveyardPlay = flashback.isEmpty()
                    && !isDisturb
                    && !isHarmonize
                    && !grantedFlashback
                    && !staticFlashback
                    && !grantedGraveyardCardCast
                    && castingPermissionService.hasGraveyardPlayPermission(gameData, card, playerId);
            boolean isGraveyardCast = graveyardCast.isPresent()
                    && flashback.isEmpty()
                    && !isDisturb
                    && !isHarmonize
                    && !grantedFlashback
                    && !staticFlashback
                    && !grantedGraveyardCardCast
                    && !isGrantedGraveyardPlay
                    && castingPermissionService.isGraveyardCastAvailable(gameData, playerId, card, graveyardCast.get());

            // Check if this card is castable via a Muldrotha-style graveyard permanent cast effect
            boolean isGrantedGraveyardCast = false;
            if (flashback.isEmpty() && !isDisturb && !isHarmonize && !grantedFlashback && !staticFlashback && !grantedGraveyardCardCast
                    && !isGrantedGraveyardPlay && !isGraveyardCast) {
                isGrantedGraveyardCast = castingPermissionService
                        .findGraveyardCastSourcePermanentId(gameData, playerId, card).isPresent();
            }

            Optional<CastingPermissionService.FilteredGraveyardPermission> filteredGraveyardPermission =
                    flashback.isEmpty()
                    && !isDisturb
                    && !isHarmonize
                    && !grantedFlashback
                    && !staticFlashback
                    && !grantedGraveyardCardCast
                    && !isGrantedGraveyardPlay
                    && !isGraveyardCast
                    && !isGrantedGraveyardCast
                    ? castingPermissionService.findFilteredGraveyardPermission(gameData, playerId, card)
                    : Optional.empty();
            boolean isGrantedCyclingGraveyardCast = filteredGraveyardPermission.isPresent();

            boolean isJumpStart = !graveyardAbilitiesSuppressed
                    && (card.getCastingOption(JumpStartCast.class).isPresent()
                    || hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.JUMP_START, Zone.GRAVEYARD)
                    || gameData.hasGrantedCardAbility(card.getId(), GrantedCardAbilityEffect.Ability.JUMP_START))
                    && flashback.isEmpty()
                    && !isDisturb
                    && !isHarmonize
                    && !grantedFlashback
                    && !staticFlashback
                    && !grantedGraveyardCardCast
                    && !isGrantedGraveyardPlay
                    && !isGraveyardCast
                    && !isGrantedGraveyardCast
                    && !isGrantedCyclingGraveyardCast
                    && !gameData.playerHands.getOrDefault(playerId, List.of()).isEmpty();

            // Retrace (CR 702.81): castable from the graveyard for its normal mana cost if the
            // player has a land card in hand to discard as the additional cost.
            boolean isRetrace = !graveyardAbilitiesSuppressed
                    && (card.getCastingOption(Retrace.class).isPresent()
                    || hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.RETRACE, Zone.GRAVEYARD))
                    && flashback.isEmpty()
                    && !isDisturb
                    && !isHarmonize
                    && !grantedFlashback
                    && !staticFlashback
                    && !grantedGraveyardCardCast
                    && !isGrantedGraveyardPlay
                    && !isGraveyardCast
                    && !isGrantedGraveyardCast
                    && !isGrantedCyclingGraveyardCast
                    && !isJumpStart
                    && gameData.playerHands.getOrDefault(playerId, List.of()).stream()
                            .anyMatch(c -> c.hasType(CardType.LAND));

            boolean isMayCastTopInstantOrSorcery = flashback.isEmpty()
                    && !isDisturb
                    && !isHarmonize
                    && !grantedFlashback
                    && !staticFlashback
                    && !grantedGraveyardCardCast
                    && !isGrantedGraveyardPlay
                    && !isGraveyardCast
                    && !isGrantedGraveyardCast
                    && !isGrantedCyclingGraveyardCast
                    && !isJumpStart
                    && !isRetrace
                    && castingPermissionService.canCastTopInstantOrSorceryFromGraveyard(gameData, playerId, card);

            if (flashback.isEmpty() && !isDisturb && !isHarmonize && !grantedFlashback && !staticFlashback && !grantedGraveyardCardCast && !isGraveyardCast
                    && !isGrantedGraveyardCast && !isGrantedGraveyardPlay && !isJumpStart && !isRetrace
                    && !isGrantedCyclingGraveyardCast && !isMayCastTopInstantOrSorcery && !grantedAdventure) {
                continue;
            }

            boolean sneakPermission = isGrantedCyclingGraveyardCast
                    && filteredGraveyardPermission.get().permission().sneak();
            if (!sneakPermission && !castingPermissionService.canCastWithTiming(gameData, playerId, castHalf,
                    isActivePlayer, isMainPhase, stackEmpty)) {
                continue;
            }

            // A GraveyardCast or a static permission may override the normal mana cost with an
            // alternate one paid instead (e.g. Worldheart Phoenix or Ninja Teen).
            String graveyardAlternateManaCost = isGraveyardCast
                    ? graveyardCast.map(GraveyardCast::alternateManaCost).orElse(null)
                    : isGrantedCyclingGraveyardCast
                    ? filteredGraveyardPermission.get().permission().alternateManaCost()
                    : null;
            // GraveyardCast, granted flashback, static flashback, granted graveyard cast, and granted
            // graveyard play use the card's mana cost
            String manaCostStr;
            if (graveyardAlternateManaCost != null) {
                manaCostStr = graveyardAlternateManaCost;
            } else if (isDisturb) {
                manaCostStr = disturb.get().getCost(ManaCastingCost.class).map(ManaCastingCost::manaCost).orElse(null);
            } else if (isHarmonize) {
                manaCostStr = harmonize.map(h -> h.getCost(ManaCastingCost.class)
                                .map(ManaCastingCost::manaCost).orElse(null))
                        .orElse(gameData.baseManaCostOf(castHalf) != null
                                ? gameData.baseManaCostOf(castHalf) : gameData.baseManaCostOf(card));
            } else if (staticFlashback) {
                manaCostStr = grantedFlashbackOption.get()
                        .getCost(ManaCastingCost.class).map(ManaCastingCost::manaCost).orElse(null);
            } else if (grantedFlashback) {
                manaCostStr = gameData.grantedFlashbackCost(card.getId());
                if (manaCostStr == null) {
                    manaCostStr = gameData.baseManaCostOf(castHalf) != null
                            ? gameData.baseManaCostOf(castHalf) : gameData.baseManaCostOf(card);
                }
            } else if (isGraveyardCast || grantedFlashback || staticFlashback || grantedGraveyardCardCast
                    || isGrantedGraveyardCast || isGrantedGraveyardPlay || isRetrace
                    || isJumpStart || isGrantedCyclingGraveyardCast || isMayCastTopInstantOrSorcery
                    || grantedAdventure) {
                manaCostStr = gameData.baseManaCostOf(castHalf) != null
                        ? gameData.baseManaCostOf(castHalf) : gameData.baseManaCostOf(card);
            } else {
                manaCostStr = flashback.get().getCost(ManaCastingCost.class).map(ManaCastingCost::manaCost).orElse(null);
            }
            if (manaCostStr == null) {
                // Flashback with no mana cost — e.g. Group Project's "tap three creatures" cost.
                if (flashback.isPresent()
                        && castingCostService.canPayFlashbackLifeCost(gameData, playerId, flashback.get())
                        && castingCostService.canPayFlashbackPermanentCosts(
                        gameData, playerId, flashback.get())) {
                // Flashback with no mana cost — e.g. Group Project's tap cost or Dread Return's
                // sacrifice cost.
                    playable.add(i);
                }
                continue;
            }
            if (flashback.isPresent()
                    && !castingCostService.canPayFlashbackLifeCost(gameData, playerId, flashback.get())) {
                continue;
            }
            if (flashback.isPresent()
                    && (!flashback.get().getCosts(SacrificePermanentsCost.class).isEmpty()
                    || !flashback.get().getCosts(SacrificeXPermanentsCastingCost.class).isEmpty())
                    && !castingCostService.canPayFlashbackSacrificeCost(gameData, playerId, flashback.get())) {
                continue;
            }
            ManaPool pool = gameData.playerManaPools.get(playerId);
            boolean cardHasFlashback = flashback.isPresent() || grantedFlashback || staticFlashback;
            ManaCost reducedCost = castingCostService.applyColoredManaCostReductions(
                    gameData, playerId, card, new ManaCost(manaCostStr), cardHasFlashback);
            ManaCost cost = gameQueryService.canPayBlackManaWithLife(gameData, playerId)
                    ? reducedCost.withBlackManaAsPhyrexian() : reducedCost;
            int baseAdditionalCost = castingCostService.getCastCostModifier(
                    gameData, playerId, card, cardHasFlashback, 0, Zone.GRAVEYARD);
            if (castingPermissionService.flashTimingRequiresAlternateCast(gameData, playerId, card)) continue;
            int additionalCost = baseAdditionalCost
                    + castingPermissionService.flashSurcharge(gameData, playerId, card);
            boolean paysLifeEqualToManaValue = isGrantedCyclingGraveyardCast
                    && filteredGraveyardPermission.get().permission().alternateCost()
                    instanceof PayLifeEqualToSpellManaValueCost;
            // Flashback-only mana and graveyard-only mana are exposed only for their matching
            // graveyard cast paths.
            ManaPool paymentPool = pool;
            if (isColoredSpellWithoutX(gameData, castHalf)
                    && pool.getColoredSpellWithoutXOnlyColorless() > 0) {
                paymentPool = new ManaPool(pool);
                paymentPool.promoteColoredSpellWithoutXOnlyMana();
            }
            if (isGrantedCyclingGraveyardCast
                    && filteredGraveyardPermission.get().permission().requiresLifeLossAbilityMana()) {
                paymentPool = pool.lifeLossAbilityManaPool();
            }
            ManaPool finalPaymentPool = paymentPool;
            boolean canPayMana = paysLifeEqualToManaValue
                    ? gameData.getLife(playerId) >= gameData.manaValueOf(card)
                    && gameQueryService.canPlayerLoseLife(gameData, playerId)
                    && gameQueryService.canPayLifeForCosts(gameData)
                    && new ManaCost("{0}").canPayWithAdditionalGenericCost(
                    finalPaymentPool, 0, additionalCost)
                    : card.isRequiresNoMana()
                    ? (card.hasKeyword(Keyword.CONVOKE)
                    || hasSpellCastingAbilityGrant(gameData, playerId, card, Keyword.CONVOKE, Zone.GRAVEYARD))
                    && cost.canPayWithConvoke(new ManaPool(), additionalCost
                    - maximumDelveReductionForGraveyardCast(gameData, playerId, card, cost, additionalCost),
                    availableConvokeContributions(gameData,
                            gameData.playerBattlefields.getOrDefault(playerId, List.of()), 0))
                    : isDisturb
                    ? cost.canPayForDisturbFromGraveyard(finalPaymentPool, 0, additionalCost)
                    : cardHasFlashback
                    ? cost.canPayFlashbackFromGraveyard(finalPaymentPool, additionalCost)
                    : cost.canPayFromGraveyard(finalPaymentPool, additionalCost);
            if (!card.isRequiresNoMana()
                    && !cardHasFlashback && !isDisturb && !isHarmonize && graveyardAlternateManaCost == null) {
                canPayMana |= castingCostService.canPayDiscardAlternativeCostFromBattlefield(
                        gameData, playerId, castHalf);
            }
            if (isHarmonize) {
                canPayMana = canPayMana || gameData.playerBattlefields.getOrDefault(playerId, List.of()).stream()
                        .filter(permanent -> !permanent.isTapped() && gameQueryService.isCreature(gameData, permanent)
                                && !gameQueryService.cantBeChosen(gameData, permanent))
                        .mapToInt(permanent -> Math.max(0, gameQueryService.getEffectivePower(gameData, permanent)))
                        .anyMatch(power -> cost.canPayFromGraveyard(finalPaymentPool, 0, additionalCost - power));
            }
            if (!canPayMana) {
                continue;
            }

            if (isGrantedCyclingGraveyardCast) {
                int escapeExileCount = filteredGraveyardPermission.get().permission().additionalGraveyardExileCount();
                long availableCards = graveyard.stream().filter(c -> c != graveyardCard).count();
                if (availableCards < escapeExileCount) {
                    continue;
                }
            }
            if (grantedGraveyardCardCast) {
                GameData.GraveyardCardCastPermission permission =
                        gameData.graveyardCardCastPermission(card.getId(), playerId).orElse(null);
                int escapeExileCount = permission == null ? 0 : permission.additionalGraveyardExileCount();
                long availableCards = graveyard.stream().filter(c -> c != graveyardCard).count();
                if (availableCards < escapeExileCount) {
                    continue;
                }
            }

            if (flashback.isPresent() && !castingCostService.canPayFlashbackPermanentCosts(
                    gameData, playerId, flashback.get())) {
                continue;
            }

            // For GraveyardCast with ExileCardsFromGraveyardCost, check that enough
            // qualifying cards exist in the graveyard (excluding the card being cast)
            if (isGraveyardCast) {
                ExileCardsFromGraveyardCost exileNCost = card.getCastingCosts().stream()
                        .filter(ExileCardsFromGraveyardCost.class::isInstance)
                        .map(ExileCardsFromGraveyardCost.class::cast)
                        .filter(ExileCardsFromGraveyardCost::exactFromYourGraveyard)
                        .findFirst().orElse(null);
                if (exileNCost != null) {
                    long availableCards = graveyard.stream()
                            .filter(c -> c != graveyardCard)
                            .filter(c -> (exileNCost.requiredType() == null || c.hasType(exileNCost.requiredType()))
                                    && (exileNCost.predicate() == null
                                    || predicateEvaluationService.matchesCardPredicate(c, exileNCost.predicate(), null, gameData)))
                            .count();
                    if (availableCards < exileNCost.count()) {
                        continue;
                    }
                }
            }

            // Aftermath / flashback halves may carry additional cast costs (e.g. Finish's
            // sacrifice a creature) on the cast half, not the parent split card.
            if (!castingCostService.canPayAdditionalSpellCostsFromGraveyard(gameData, playerId, castHalf)) {
                continue;
            }
            if (isGrantedCyclingGraveyardCast
                    && !canPayFilteredGraveyardPermissionCosts(gameData, playerId,
                    filteredGraveyardPermission.get().permission().additionalCosts())) {
                continue;
            }

            playable.add(i);
        }

        return playable;
    }

    /** A card of a graveyard, at {@code index}, with the characteristics it may be cast as. */
    private record GraveyardCastCandidate(int index, Card card) {
    }

    /**
     * Each card of {@code graveyard} with the characteristics it may be cast as: a split card cast for its mana cost
     * as either half, each with its own characteristics ({@link SplitCardCastSupport#castableHalves}); an aftermath
     * split card, whose graveyard half is cast as its flashback, and any other card as itself.
     */
    private static List<GraveyardCastCandidate> graveyardCastCandidates(List<Card> graveyard) {
        List<GraveyardCastCandidate> candidates = new ArrayList<>();
        for (int i = 0; i < graveyard.size(); i++) {
            Card card = graveyard.get(i);
            List<Card> halves = SplitCardCastSupport.isSplitCard(card) && !card.isAftermathSplitCard()
                    ? SplitCardCastSupport.castableHalves(card) : List.of(card);
            for (Card half : halves) {
                candidates.add(new GraveyardCastCandidate(i, half));
            }
        }
        return candidates;
    }

    private boolean canPayFilteredGraveyardPermissionCosts(GameData gameData, UUID playerId,
                                                            List<CastingCost> costs) {
        for (CastingCost cost : costs) {
            if (cost instanceof LifeCastingCost lifeCost) {
                if (!gameQueryService.canPayLifeForCosts(gameData, playerId)
                        || gameData.getLife(playerId) < lifeCost.amount()) {
                    return false;
                }
            } else if (cost instanceof DiscardCardCastingCost) {
                if (gameData.playerHands.getOrDefault(playerId, List.of()).isEmpty()) {
                    return false;
                }
            } else if (cost instanceof ReturnPermanentsCost returnCost) {
                List<Permanent> battlefield = gameData.playerBattlefields.getOrDefault(playerId, List.of());
                long matchingCount = battlefield.stream()
                        .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                                gameData, permanent, returnCost.filter()))
                        .count();
                if (matchingCount < returnCost.count()) {
                    return false;
                }
            } else if (cost instanceof SacrificePermanentsCost sacrificeCost) {
                long matchingPermanents = gameData.playerBattlefields
                        .getOrDefault(playerId, List.of())
                        .stream()
                        .filter(permanent -> gameQueryService.canChooseToSacrificeForCosts(gameData, permanent))
                        .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(
                                permanent, sacrificeCost.filter(),
                                FilterContext.of(gameData).withSourceControllerId(playerId)))
                        .count();
                if (matchingPermanents < sacrificeCost.count()) {
                    return false;
                }
            } else {
                return false;
            }
        }
        return true;
    }
}
