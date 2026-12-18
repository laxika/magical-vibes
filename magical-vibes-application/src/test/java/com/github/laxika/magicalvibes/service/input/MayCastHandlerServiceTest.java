package com.github.laxika.magicalvibes.service.input;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.effect.CastCardEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostIncreaseSupport;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.effect.MayCastCommanderFromCommandZoneWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.PayFreeCastCostIncreaseEffect;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.OracleData;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.effect.normalfx.AlternativeCostPaymentSupport;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SpellFace;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.effect.TargetSpec;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PlayTargetCardFromGraveyardWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastFromHandWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.MayCastForMiracleCostEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsArtifactPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.spell.SpellCastFinalizer;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.spell.SpellCastingService;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.service.target.ValidTargetService;
import com.github.laxika.magicalvibes.networking.message.ValidTargetsResponse;

@ExtendWith(MockitoExtension.class)
class MayCastHandlerServiceTest {

    @Mock private InputCompletionService inputCompletionService;
    @Mock private GameQueryService gameQueryService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private GraveyardService graveyardService;
    @Mock private GameLogService gameLogService;
    @Mock private PlayerInputService playerInputService;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private SpellCastFinalizer spellCastFinalizer;
    @Mock private LifeSupport lifeSupport;
    @Mock private BattlefieldEntryService battlefieldEntryService;
    @Mock private ExileService exileService;
    @Mock private com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;
    @Mock private com.github.laxika.magicalvibes.service.cast.PotentialManaService potentialManaService;
    @Mock private SpellCastingService spellCastingService;
    @Mock private TargetLegalityService targetLegalityService;
    @Mock private ValidTargetService validTargetService;
    @Mock private com.github.laxika.magicalvibes.service.effect.normalfx.ExileCastTargetSupport exileCastTargetSupport;

    @Mock private com.github.laxika.magicalvibes.service.effect.normalfx.CopySupport copySupport;
    @Mock private com.github.laxika.magicalvibes.service.effect.cost.AdditionalSpellCostService additionalSpellCostService;
    @Mock private com.github.laxika.magicalvibes.service.effect.normalfx.DealDividedDamageSupport dealDividedDamageSupport;
    @Mock private com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastSupport exileFreeCastSupport;
    @Mock private com.github.laxika.magicalvibes.service.cast.CastingCostService castingCostService;
    @Mock private com.github.laxika.magicalvibes.service.cast.CastingPermissionService castingPermissionService;
    @Mock private com.github.laxika.magicalvibes.service.GameActionAvailabilityService gameActionAvailabilityService;
    @Mock private com.github.laxika.magicalvibes.service.effect.normalfx.ExileFreeCastQueueSupport exileFreeCastQueueSupport;
    @Mock private FreeCastCostIncreaseSupport freeCastCostIncreaseSupport;
    @Mock private com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastCostAnnouncementSupport
            freeCastCostAnnouncementSupport;

    @Mock private com.github.laxika.magicalvibes.service.spell.CastSessionService castSessionService;

    @InjectMocks
    private MayCastHandlerService svc;

    private GameData gd;
    private Player player1;
    private Player player2;

    private static final UUID PLAYER1_ID = UUID.randomUUID();
    private static final UUID PLAYER2_ID = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        player1 = new Player(PLAYER1_ID, "Alice");
        player2 = new Player(PLAYER2_ID, "Bob");

        gd = new GameData(UUID.randomUUID(), "test-game", PLAYER1_ID, "Alice");
        gd.playerIds.addAll(List.of(PLAYER1_ID, PLAYER2_ID));
        gd.orderedPlayerIds.addAll(List.of(PLAYER1_ID, PLAYER2_ID));
        gd.playerIdToName.put(PLAYER1_ID, "Alice");
        gd.playerIdToName.put(PLAYER2_ID, "Bob");
        gd.playerBattlefields.put(PLAYER1_ID, new ArrayList<>());
        gd.playerBattlefields.put(PLAYER2_ID, new ArrayList<>());
        gd.playerGraveyards.put(PLAYER1_ID, new ArrayList<>());
        gd.playerGraveyards.put(PLAYER2_ID, new ArrayList<>());
        gd.playerDecks.put(PLAYER1_ID, new ArrayList<>());
        gd.playerDecks.put(PLAYER2_ID, new ArrayList<>());
        gd.playerHands.put(PLAYER1_ID, new ArrayList<>());
        gd.playerHands.put(PLAYER2_ID, new ArrayList<>());
        gd.playerManaPools.put(PLAYER1_ID, new com.github.laxika.magicalvibes.model.ManaPool());
        gd.playerManaPools.put(PLAYER2_ID, new com.github.laxika.magicalvibes.model.ManaPool());

        org.springframework.test.util.ReflectionTestUtils.setField(
                svc, "exileFreeCastQueueSupport", exileFreeCastQueueSupport);
        org.springframework.test.util.ReflectionTestUtils.setField(
                svc, "freeCastCostIncreaseSupport", freeCastCostIncreaseSupport);
        org.springframework.test.util.ReflectionTestUtils.setField(
                svc, "freeCastCostAnnouncementSupport", freeCastCostAnnouncementSupport);
        // The real target collector over the mocked legality checks: a spell those take as one target keeps its
        // cast's own one-target choice.
        com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastTargetSupport freeCastTargetSupport =
                new com.github.laxika.magicalvibes.service.effect.normalfx.FreeCastTargetSupport(
                        gameQueryService, targetLegalityService);
        org.springframework.test.util.ReflectionTestUtils.setField(
                freeCastTargetSupport, "playerInputService", playerInputService);
        org.springframework.test.util.ReflectionTestUtils.setField(
                svc, "freeCastTargetSupport", freeCastTargetSupport);
        org.springframework.test.util.ReflectionTestUtils.setField(svc, "castSessionService", castSessionService);
        org.springframework.test.util.ReflectionTestUtils.setField(svc, "rippleFreeCastSupport",
                new com.github.laxika.magicalvibes.service.effect.normalfx.RippleFreeCastSupport(
                        interactionHandlerRegistry));
        // The real payment recorder over the mocked spell payment: a targeted alternative-cost cast pays once its
        // target is chosen.
        AlternativeCostPaymentSupport alternativeCostPaymentSupport =
                new AlternativeCostPaymentSupport(gameQueryService, lifeSupport);
        org.springframework.test.util.ReflectionTestUtils.setField(
                alternativeCostPaymentSupport, "spellCastingService", spellCastingService);
        org.springframework.test.util.ReflectionTestUtils.setField(
                svc, "alternativeCostPaymentSupport", alternativeCostPaymentSupport);
        lenient().when(spellCastingService.hasRequiredGraveyardTargets(any(), any(), any(), any(), anyInt(), any()))
                .thenReturn(true);
        lenient().when(freeCastCostAnnouncementSupport.announcedEffects(any(), any(), any(), any(), any()))
                .thenAnswer(invocation -> new ArrayList<>(invocation.<List<?>>getArgument(4)));
        lenient().when(freeCastCostIncreaseSupport.payOrAsk(any(), any(), any(), any(), any(), any()))
                .thenReturn(FreeCastCostIncreaseSupport.Payment.PAID);
        lenient().when(freeCastCostIncreaseSupport.payOrDefer(any(), any(), any(), any(), any(), any()))
                .thenReturn(FreeCastCostIncreaseSupport.Payment.PAID);
        lenient().when(freeCastCostIncreaseSupport.payableWithManaAbilities(any(), any(), any(), any()))
                .thenReturn(true);
        lenient().when(additionalSpellCostService.satisfiable(any(), any(), any())).thenReturn(true);
        lenient().when(additionalSpellCostService.satisfiableForGraveyardCast(any(), any(), any())).thenReturn(true);
        lenient().when(additionalSpellCostService.satisfiableWithoutManaCost(any(), any(), any())).thenReturn(true);
        lenient().when(castingPermissionService.mayBeginCastDuringResolution(any(), any(), any())).thenReturn(true);
        lenient().when(validTargetService.computeValidTargetsForSpell(any(), any(), any(), any(), any(), any()))
                .thenAnswer(inv -> everyPermanentAndPlayerLegal());
    }

    /**
     * Gives {@code card} an additional cost the cast session doesn't ask yet (a life payment), so the legacy cast
     * makes it.
     */
    private static void leaveToTheLegacyCast(Card card) {
        card.addCastingCost(new com.github.laxika.magicalvibes.model.effect.PayLifeCost(1));
    }

    /**
     * The target legality service's answer when every permanent on the battlefield and every player is a legal
     * target, so tests exercise only the handler's own filtering by the spell's target kinds and filter.
     */
    private ValidTargetsResponse everyPermanentAndPlayerLegal() {
        List<UUID> permanents = new ArrayList<>();
        for (UUID playerId : gd.orderedPlayerIds) {
            gd.playerBattlefields.get(playerId).forEach(permanent -> permanents.add(permanent.getId()));
        }
        return new ValidTargetsResponse(permanents, List.copyOf(gd.orderedPlayerIds), 1, 1, "");
    }


    private Card createSorcery(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.SORCERY);
        card.setManaCost("1U");
        return card;
    }

    private Card createInstant(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.INSTANT);
        card.setManaCost("R");
        return card;
    }

    private Card createCreature(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("1G");
        card.setPower(2);
        card.setToughness(2);
        return card;
    }

    private Card createLand(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.LAND);
        return card;
    }

    private Card createArtifact(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.ARTIFACT);
        card.setManaCost("2");
        return card;
    }

    private PendingMayAbility abilityFor(Card card) {
        return new PendingMayAbility(card, PLAYER1_ID, List.of(), GameText.plain("May cast " + card.getName()));
    }

    @Nested
    @DisplayName("Casting an artifact by paying life equal to its mana value")
    class ArtifactForLife {

        private Card mindStone() {
            Card artifact = createArtifact("Mind Stone");
            artifact.setManaCost("{2}");
            gd.playerLifeTotals.put(PLAYER1_ID, 10);
            when(gameQueryService.canPlayerLoseLife(gd, PLAYER1_ID)).thenReturn(true);
            when(gameQueryService.canPayLifeForCosts(gd)).thenReturn(true);
            when(gameQueryService.cardHasType(artifact, CardType.ARTIFACT, gd, PLAYER1_ID)).thenReturn(true);
            return artifact;
        }

        private Card inGraveyard(Card artifact) {
            gd.playerGraveyards.get(PLAYER1_ID).add(artifact);
            when(gameQueryService.findCardInGraveyardById(gd, artifact.getId())).thenReturn(artifact);
            when(gameQueryService.findGraveyardOwnerById(gd, artifact.getId())).thenReturn(PLAYER1_ID);
            when(gameQueryService.canCastSpellFromZone(gd, artifact, Zone.GRAVEYARD, PLAYER1_ID)).thenReturn(true);
            return artifact;
        }

        @Test
        @DisplayName("An artifact in hand goes to the cast session for life, staying in hand if not cast")
        void handArtifactGoesToTheCastSession() {
            Card artifact = mindStone();
            gd.playerHands.get(PLAYER1_ID).add(artifact);

            svc.handleMayCastArtifactFromHandOrGraveyardByPayingLifeEqualToManaValue(
                    gd, player1, true, abilityFor(artifact));

            verify(castSessionService).castFromHand(eq(gd), eq(player1), eq(PLAYER1_ID), eq(artifact.getId()),
                    argThat(cast -> cast.paysLifeEqualToManaValue() && cast.replacementManaCost() == null
                            && cast.followUp().notCastDestination() == PayFreeCastCostIncreaseEffect.IfNotCast.HAND),
                    eq(false));
            verifyNoInteractions(lifeSupport);
            assertThat(gd.playerHands.get(PLAYER1_ID)).contains(artifact);
        }

        @Test
        @DisplayName("An artifact in the graveyard goes to the cast session for life, staying there if not cast")
        void graveyardArtifactGoesToTheCastSession() {
            Card artifact = inGraveyard(mindStone());

            svc.handleMayCastArtifactFromHandOrGraveyardByPayingLifeEqualToManaValue(
                    gd, player1, true, abilityFor(artifact));

            verify(castSessionService).castFromGraveyard(eq(gd), eq(player1), eq(PLAYER1_ID), eq(artifact.getId()),
                    argThat(cast -> cast.paysLifeEqualToManaValue()
                            && cast.followUp().notCastDestination()
                            == PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_IN_GRAVEYARD), eq(false));
            verifyNoInteractions(permanentRemovalService);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("One whose additional costs the cast session can't have paid is cast by the legacy cast for life")
        void unpayableAdditionalCostStaysOnTheLegacyCast() {
            Card artifact = inGraveyard(mindStone());
            when(additionalSpellCostService.satisfiable(gd, PLAYER1_ID, artifact)).thenReturn(false);

            svc.handleMayCastArtifactFromHandOrGraveyardByPayingLifeEqualToManaValue(
                    gd, player1, true, abilityFor(artifact));

            verifyNoInteractions(castSessionService);
            verify(lifeSupport).applyLifePayment(eq(gd), eq(PLAYER1_ID), eq(2), anyString());
            verify(permanentRemovalService).removeCardFromGraveyardById(gd, artifact.getId());
            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.getCard()).isSameAs(artifact);
                assertThat(entry.getSourceZone()).isEqualTo(Zone.GRAVEYARD);
            });
        }
    }


    @Nested
    @DisplayName("buildValidSpellTargets")
    class BuildValidSpellTargets {

        @Test
        @DisplayName("Returns only player IDs for player-only targeting effects")
        void returnsOnlyPlayerIdsForPlayerOnlyTargeting() {
            List<CardEffect> effects = List.of(new MillEffect(5, Subjects.targetPlayer()));
            Card card = createSorcery("Tome Scour");

            List<UUID> targets = svc.buildValidSpellTargets(gd, card, effects);

            assertThat(targets).containsExactlyInAnyOrder(PLAYER1_ID, PLAYER2_ID);
        }

        @Test
        @DisplayName("Returns only permanent IDs for permanent-only targeting effects")
        void returnsOnlyPermanentIdsForPermanentOnlyTargeting() {
            Card card = createInstant("Shock");
            List<CardEffect> effects = List.of(DealDamageEffect.toAnyTarget(2));

            Permanent creature = new Permanent(createCreature("Bear"));
            gd.playerBattlefields.get(PLAYER1_ID).add(creature);
            when(gameQueryService.isCreature(gd, creature)).thenReturn(true);

            List<UUID> targets = svc.buildValidSpellTargets(gd, card, effects);

            // DealDamageEffect can target both permanents and players
            assertThat(targets).contains(creature.getId(), PLAYER1_ID, PLAYER2_ID);
        }

        @Test
        @DisplayName("Does not include permanents when no effect can target permanents")
        void doesNotIncludePermanentsWhenNoEffectTargetsPermanents() {
            Card card = createSorcery("Mill Spell");
            List<CardEffect> effects = List.of(new MillEffect(3, Subjects.targetPlayer()));

            Permanent creature = new Permanent(createCreature("Bear"));
            gd.playerBattlefields.get(PLAYER1_ID).add(creature);

            List<UUID> targets = svc.buildValidSpellTargets(gd, card, effects);

            assertThat(targets).doesNotContain(creature.getId());
            assertThat(targets).containsExactlyInAnyOrder(PLAYER1_ID, PLAYER2_ID);
        }

        @Test
        @DisplayName("Filters permanents by PermanentPredicateTargetFilter when present")
        void filtersPermanentsByPredicateFilter() {
            Card card = createInstant("Shatter");
            PermanentPredicateTargetFilter filter =
                    new PermanentPredicateTargetFilter(new PermanentIsArtifactPredicate(), "Target must be an artifact");
            CardEffect effect = new CardEffect() {
                @Override public TargetSpec targetSpec() { return TargetSpec.benign(TargetPredicates.permanent()); }
            };
            card.target(filter).addSpellEffect(effect);
            List<CardEffect> effects = List.of(effect);

            Permanent artifact = new Permanent(createArtifact("Sol Ring"));
            Permanent creature = new Permanent(createCreature("Bear"));
            gd.playerBattlefields.get(PLAYER1_ID).add(artifact);
            gd.playerBattlefields.get(PLAYER1_ID).add(creature);

            when(predicateEvaluationService.matchesPermanentPredicate(eq(artifact), any(), any()))
                    .thenReturn(true);
            when(predicateEvaluationService.matchesPermanentPredicate(eq(creature), any(), any()))
                    .thenReturn(false);

            List<UUID> targets = svc.buildValidSpellTargets(gd, card, effects);

            assertThat(targets).containsExactly(artifact.getId());
        }

        @Test
        @DisplayName("Returns empty list when no valid targets exist")
        void returnsEmptyWhenNoValidTargets() {
            Card card = createInstant("Lightning Bolt");
            CardEffect effect = new CardEffect() {
                @Override public TargetSpec targetSpec() { return TargetSpec.benign(TargetPredicates.permanent()); }
            };
            List<CardEffect> effects = List.of(effect);

            // No permanents on battlefield, no canTargetPlayer
            List<UUID> targets = svc.buildValidSpellTargets(gd, card, effects);

            assertThat(targets).isEmpty();
        }

        @Test
        @DisplayName("Includes graveyard-card targets for alternate casts")
        void includesGraveyardCardTargets() {
            Card card = createSorcery("Call to the Netherworld");
            Card graveyardCard = createCreature("Walking Corpse");
            gd.playerGraveyards.get(PLAYER1_ID).add(graveyardCard);
            CardEffect effect = ReturnCardFromGraveyardEffect.builder()
                    .destination(GraveyardChoiceDestination.HAND)
                    .targetGraveyard(true)
                    .build();
            when(validTargetService.computeValidTargetsForSpell(
                    eq(gd), eq(card), eq(PLAYER1_ID), eq(List.of()), eq(0), eq(null)))
                    .thenReturn(new ValidTargetsResponse(
                            List.of(), List.of(), List.of(graveyardCard.getId()), List.of(), 1, 1, ""));

            assertThat(svc.buildValidSpellTargets(gd, card, List.of(effect), PLAYER1_ID))
                    .containsExactly(graveyardCard.getId());
        }

        @Test
        @DisplayName("Only adds creatures in default fallback (no target filter)")
        void onlyAddsCreaturesInDefaultFallback() {
            Card card = createInstant("Bolt");
            CardEffect effect = new CardEffect() {
                @Override public TargetSpec targetSpec() { return TargetSpec.benign(TargetPredicates.permanent()); }
            };
            List<CardEffect> effects = List.of(effect);

            Permanent creature = new Permanent(createCreature("Bear"));
            Permanent nonCreature = new Permanent(createArtifact("Mox"));
            gd.playerBattlefields.get(PLAYER1_ID).add(creature);
            gd.playerBattlefields.get(PLAYER1_ID).add(nonCreature);

            when(gameQueryService.isCreature(gd, creature)).thenReturn(true);
            when(gameQueryService.isCreature(gd, nonCreature)).thenReturn(false);

            List<UUID> targets = svc.buildValidSpellTargets(gd, card, effects);

            assertThat(targets).containsExactly(creature.getId());
        }

        @Test
        @DisplayName("Includes permanents when PermanentPredicateTargetFilter is set even if no effect has canTargetPermanent")
        void includesPermanentsWhenFilterSetEvenWithoutEffectFlag() {
            Card card = createInstant("Targeted Spell");
            PermanentPredicateTargetFilter filter =
                    new PermanentPredicateTargetFilter(new PermanentIsArtifactPredicate(), "Target must be an artifact");
            // Use target() to register the filter on the card, but use a plain DrawCardEffect in the effects list
            card.target(filter).addSpellEffect(new DrawCardEffect(1));

            // Effect doesn't declare canTargetPermanent, but the card has a PermanentPredicateTargetFilter
            List<CardEffect> effects = List.of(new DrawCardEffect(1));

            Permanent artifact = new Permanent(createArtifact("Sol Ring"));
            gd.playerBattlefields.get(PLAYER1_ID).add(artifact);

            when(predicateEvaluationService.matchesPermanentPredicate(eq(artifact), any(), any()))
                    .thenReturn(true);

            List<UUID> targets = svc.buildValidSpellTargets(gd, card, effects);

            assertThat(targets).contains(artifact.getId());
        }

        @Test
        @DisplayName("Returns spell IDs for spell-targeting effects")
        void returnsSpellIdsForSpellTargetingEffects() {
            Card card = createInstant("Counterspell");
            CardEffect effect = new CounterSpellEffect();
            card.addSpellEffect(effect);

            Card targetSpell = createInstant("Shock");
            gd.stack.add(new StackEntry(StackEntryType.INSTANT_SPELL, targetSpell, PLAYER2_ID,
                    targetSpell.getName(), List.of()));
            when(targetLegalityService.checkSpellTargetOnStack(
                    eq(gd), eq(targetSpell.getId()), eq(card.getTargetFilter()), eq(PLAYER1_ID), any()))
                    .thenReturn(java.util.Optional.empty());

            List<UUID> targets = svc.buildValidSpellTargets(gd, card, List.of(effect), PLAYER1_ID);

            assertThat(targets).containsExactly(targetSpell.getId());
        }
    }


    @Nested
    @DisplayName("handleLookAtTopCardMayPlayLandOrCastFreeChoice: playing the top card of the library")
    class HandleLookAtTopCardMayPlayLandOrCastFreeChoice {

        @BeforeEach
        void allowLibraryCasting() {
            lenient().when(gameQueryService.canCastSpellFromZone(
                    eq(gd), any(Card.class), eq(Zone.LIBRARY), eq(PLAYER1_ID))).thenReturn(true);
        }

        @Test
        @DisplayName("A spell is cast through the cast session for free, put into its owner's hand if it isn't cast")
        void spellGoesToTheCastSession() {
            Card card = createSorcery("Divination");
            card.addSpellEffect(new DrawCardEffect(2));
            gd.playerDecks.get(PLAYER1_ID).add(card);
            PendingMayAbility ability = abilityFor(card);

            svc.handleLookAtTopCardMayPlayLandOrCastFreeChoice(gd, player1, true, ability);

            verify(castSessionService).castFromLibrary(eq(gd), eq(player1), eq(PLAYER1_ID), eq(card.getId()),
                    argThat(cast -> "{0}".equals(cast.replacementManaCost())
                            && cast.faces().equals(java.util.Set.of(SpellFace.CARD))
                            && cast.followUp().notCastDestination() == PayFreeCastCostIncreaseEffect.IfNotCast.HAND
                            && PLAYER1_ID.equals(cast.followUp().notCastZoneOwnerId())));
            assertThat(gd.playerDecks.get(PLAYER1_ID)).containsExactly(card);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("A land is still played by the offer itself, not through the cast session")
        void landIsNotCastThroughTheSession() {
            Card land = createLand("Forest");
            gd.playerDecks.get(PLAYER1_ID).add(land);

            svc.handleLookAtTopCardMayPlayLandOrCastFreeChoice(gd, player1, true, abilityFor(land));

            verifyNoInteractions(castSessionService);
        }

        @Test
        @DisplayName("Declining puts the card into its owner's hand")
        void decliningPutsCardIntoHand() {
            Card card = createSorcery("Declined Spell");
            gd.playerDecks.get(PLAYER1_ID).add(card);
            PendingMayAbility ability = abilityFor(card);

            svc.handleLookAtTopCardMayPlayLandOrCastFreeChoice(gd, player1, false, ability);

            assertThat(gd.playerHands.get(PLAYER1_ID)).containsExactly(card);
            assertThat(gd.playerDecks.get(PLAYER1_ID)).isEmpty();
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("Left to the legacy cast, a cost increase the pool can't cover pauses the play on its payment question, the card on top")
        void costIncreasePausesThePlay() {
            Card card = createSorcery("Taxed Spell");
            gd.playerDecks.get(PLAYER1_ID).add(card);
            PendingMayAbility ability = abilityFor(card);
            leaveToTheLegacyCast(card);
            when(freeCastCostIncreaseSupport.payOrAsk(eq(gd), eq(PLAYER1_ID), eq(card), eq(card.getId()),
                    eq(Zone.LIBRARY), any())).thenReturn(FreeCastCostIncreaseSupport.Payment.ASKED);

            svc.handleLookAtTopCardMayPlayLandOrCastFreeChoice(gd, player1, true, ability);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerDecks.get(PLAYER1_ID)).containsExactly(card);
            verify(inputCompletionService, never()).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("Left to the legacy cast, a play that asks its kicker or how to pay first stops there, the card on top and nothing paid")
        void announcementPausesThePlay() {
            Card card = createSorcery("Kicked Spell");
            gd.playerDecks.get(PLAYER1_ID).add(card);
            PendingMayAbility ability = abilityFor(card);
            leaveToTheLegacyCast(card);
            when(freeCastCostAnnouncementSupport.asksBeforeTargets(eq(gd), eq(PLAYER1_ID), eq(card),
                    eq(card.getId()), eq(Zone.LIBRARY), any())).thenReturn(true);

            svc.handleLookAtTopCardMayPlayLandOrCastFreeChoice(gd, player1, true, ability);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerDecks.get(PLAYER1_ID)).containsExactly(card);
            verify(freeCastCostIncreaseSupport, never()).payOrAsk(any(), any(), any(), any(), any(), any());
            verify(inputCompletionService, never()).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("Left to the legacy cast, an unpayable cost increase leaves the card unplayed, and it goes where an unplayed card goes")
        void unpayableCostIncreasePutsTheCardIntoHand() {
            Card card = createSorcery("Taxed Spell");
            gd.playerDecks.get(PLAYER1_ID).add(card);
            PendingMayAbility ability = abilityFor(card);
            leaveToTheLegacyCast(card);
            when(freeCastCostIncreaseSupport.payOrAsk(eq(gd), eq(PLAYER1_ID), eq(card), eq(card.getId()),
                    eq(Zone.LIBRARY), any())).thenReturn(FreeCastCostIncreaseSupport.Payment.UNPAYABLE);

            svc.handleLookAtTopCardMayPlayLandOrCastFreeChoice(gd, player1, true, ability);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerHands.get(PLAYER1_ID)).containsExactly(card);
        }

        @Test
        @DisplayName("Card no longer on top returns early")
        void cardNoLongerOnTopReturnsEarly() {
            Card card = createSorcery("Gone Spell");
            Card differentCard = createSorcery("Different");
            gd.playerDecks.get(PLAYER1_ID).add(differentCard);
            PendingMayAbility ability = abilityFor(card);

            svc.handleLookAtTopCardMayPlayLandOrCastFreeChoice(gd, player1, true, ability);

            assertThat(gd.stack).isEmpty();
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("Land is played onto battlefield and increments land count")
        void landPlayedOntoBattlefield() {
            Card land = createLand("Forest");
            gd.playerDecks.get(PLAYER1_ID).add(land);
            PendingMayAbility ability = abilityFor(land);

            svc.handleLookAtTopCardMayPlayLandOrCastFreeChoice(gd, player1, true, ability);

            assertThat(gd.playerDecks.get(PLAYER1_ID)).isEmpty();
            verify(battlefieldEntryService).putPermanentOntoBattlefield(eq(gd), eq(PLAYER1_ID), any(Permanent.class));
            assertThat(gd.landsPlayedThisTurn(PLAYER1_ID)).isEqualTo(1);
            assertThat(gd.landCardsPlayedThisTurn(PLAYER1_ID)).containsExactly(land);
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("Left to the legacy cast, non-targeted sorcery is put on the stack and becomes cast from the library")
        void nonTargetedSorceryPutOnStack() {
            Card card = createSorcery("Divination");
            card.addSpellEffect(new DrawCardEffect(2));
            gd.playerDecks.get(PLAYER1_ID).add(card);
            PendingMayAbility ability = abilityFor(card);
            leaveToTheLegacyCast(card);

            svc.handleLookAtTopCardMayPlayLandOrCastFreeChoice(gd, player1, true, ability);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
            StackEntry spell = gd.stack.getFirst();
            verify(spellCastFinalizer).becomesCast(eq(gd), argThat((SpellCastFinalizer.BecomesCast cast) ->
                    cast.entry() == spell && cast.castZone() == Zone.LIBRARY));
        }

        @Test
        @DisplayName("Left to the legacy cast, non-targeted instant uses INSTANT_SPELL type")
        void nonTargetedInstantUsesInstantType() {
            Card card = createInstant("Think Twice");
            card.addSpellEffect(new DrawCardEffect(1));
            gd.playerDecks.get(PLAYER1_ID).add(card);
            PendingMayAbility ability = abilityFor(card);
            leaveToTheLegacyCast(card);

            svc.handleLookAtTopCardMayPlayLandOrCastFreeChoice(gd, player1, true, ability);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.INSTANT_SPELL);
        }

        @Test
        @DisplayName("Left to the legacy cast, creature spell uses CREATURE_SPELL type")
        void creatureSpellUsesCreatureType() {
            Card card = createCreature("Grizzly Bears");
            gd.playerDecks.get(PLAYER1_ID).add(card);
            PendingMayAbility ability = abilityFor(card);
            leaveToTheLegacyCast(card);

            svc.handleLookAtTopCardMayPlayLandOrCastFreeChoice(gd, player1, true, ability);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
        }

        @Test
        @DisplayName("Left to the legacy cast, targeted spell with no valid targets is put into its owner's hand")
        void targetedSpellNoTargetsPutsCardIntoHand() {
            Card card = createInstant("No Targets");
            CardEffect permanentOnly = new CardEffect() {
                @Override public TargetSpec targetSpec() { return TargetSpec.benign(TargetPredicates.permanent()); }
            };
            card.addSpellEffect(permanentOnly);
            gd.playerDecks.get(PLAYER1_ID).add(card);
            PendingMayAbility ability = abilityFor(card);
            leaveToTheLegacyCast(card);

            svc.handleLookAtTopCardMayPlayLandOrCastFreeChoice(gd, player1, true, ability);

            assertThat(gd.playerHands.get(PLAYER1_ID)).containsExactly(card);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("Left to the legacy cast, targeted spell with valid targets begins permanent choice")
        void targetedSpellWithTargetsBeginsChoice() {
            Card card = createSorcery("Tome Scour");
            card.addSpellEffect(new MillEffect(5, Subjects.targetPlayer()));
            gd.playerDecks.get(PLAYER1_ID).add(card);
            PendingMayAbility ability = abilityFor(card);
            leaveToTheLegacyCast(card);

            svc.handleLookAtTopCardMayPlayLandOrCastFreeChoice(gd, player1, true, ability);

            verify(playerInputService).beginPermanentChoice(eq(gd), eq(PLAYER1_ID), anyList(), anyString());
            verify(inputCompletionService, never()).processMayAbilitiesThenAutoPass(gd);
        }
    }


    @Nested
    @DisplayName("handlePlayLandFromLibraryChoice: CastCardEffect.play's land offer")
    class HandlePlayLandFromLibraryChoice {

        @Test
        @DisplayName("An accepted land that may still be played is played from the library as the land play")
        void acceptedLandIsPlayedAsTheLandPlay() {
            Card land = createLand("Forest");
            gd.playerDecks.get(PLAYER1_ID).add(land);
            when(castingPermissionService.canPlayLandDuringResolution(gd, PLAYER1_ID, land)).thenReturn(true);

            svc.handlePlayLandFromLibraryChoice(gd, player1, true, abilityFor(land));

            assertThat(gd.playerDecks.get(PLAYER1_ID)).isEmpty();
            verify(battlefieldEntryService).putPermanentOntoBattlefield(eq(gd), eq(PLAYER1_ID), any(Permanent.class));
            assertThat(gd.landsPlayedThisTurn(PLAYER1_ID)).isEqualTo(1);
            assertThat(gd.landCardsPlayedThisTurn(PLAYER1_ID)).containsExactly(land);
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("A declined land stays in the library and no land play is used")
        void declinedLandStaysInTheLibrary() {
            Card land = createLand("Forest");
            gd.playerDecks.get(PLAYER1_ID).add(land);

            svc.handlePlayLandFromLibraryChoice(gd, player1, false, abilityFor(land));

            assertThat(gd.playerDecks.get(PLAYER1_ID)).containsExactly(land);
            verify(battlefieldEntryService, never()).putPermanentOntoBattlefield(any(), any(), any(Permanent.class));
            assertThat(gd.landsPlayedThisTurn(PLAYER1_ID)).isZero();
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("A land that may no longer be played when the offer is answered stays in the library")
        void landNoLongerPlayableStaysInTheLibrary() {
            Card land = createLand("Forest");
            gd.playerDecks.get(PLAYER1_ID).add(land);
            when(castingPermissionService.canPlayLandDuringResolution(gd, PLAYER1_ID, land)).thenReturn(false);

            svc.handlePlayLandFromLibraryChoice(gd, player1, true, abilityFor(land));

            assertThat(gd.playerDecks.get(PLAYER1_ID)).containsExactly(land);
            verify(battlefieldEntryService, never()).putPermanentOntoBattlefield(any(), any(), any(Permanent.class));
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("A land that left the library is not played")
        void landThatLeftTheLibraryIsNotPlayed() {
            Card land = createLand("Forest");

            svc.handlePlayLandFromLibraryChoice(gd, player1, true, abilityFor(land));

            verify(battlefieldEntryService, never()).putPermanentOntoBattlefield(any(), any(), any(Permanent.class));
            assertThat(gd.landsPlayedThisTurn(PLAYER1_ID)).isZero();
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
        }
    }


    @Nested
    @DisplayName("handleCastCardFromGraveyardChoice: casting a target instant or sorcery card from a graveyard")
    class HandleCastFromGraveyardChoice {

        private CastCardEffect opponentGraveyardFree() {
            return CastCardEffect.of(Subjects.targetCard(CardPredicateUtils.instantOrSorcery(),
                    GraveyardSearchScope.OPPONENT_GRAVEYARD)).withoutPayingItsManaCost();
        }

        private CastCardEffect allGraveyardsFree() {
            return CastCardEffect.of(Subjects.targetCard(CardPredicateUtils.instantOrSorcery(),
                    GraveyardSearchScope.ALL_GRAVEYARDS)).withoutPayingItsManaCost();
        }

        private CastCardEffect controllerGraveyardPaid() {
            return CastCardEffect.of(Subjects.targetCard(CardPredicateUtils.instantOrSorcery(),
                    GraveyardSearchScope.CONTROLLERS_GRAVEYARD));
        }

        private void allowGraveyardCasting() {
            when(gameQueryService.canCastSpellFromZone(
                    eq(gd), any(Card.class), eq(Zone.GRAVEYARD), eq(PLAYER1_ID)))
                    .thenReturn(true);
            lenient().when(predicateEvaluationService.matchesCardPredicate(any(Card.class), any(CardPredicate.class),
                    any(), any(), any(), any(), any(), any(), any())).thenReturn(true);
        }

        @Test
        @DisplayName("Declining logs and calls processMayAbilitiesThenAutoPass")
        void decliningLogsAndProcesses() {
            Card card = createSorcery("Tome Scour");
            PendingMayAbility ability = abilityFor(card);

            svc.handleCastCardFromGraveyardChoice(gd, player1, false, ability, opponentGraveyardFree());

            verify(gameLogService).append(eq(gd), any(GameLogEntry.class));
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
            verifyNoInteractions(permanentRemovalService);
        }

        @Test
        @DisplayName("Graveyard casting blocked by Ashes of the Abhorrent prevents cast")
        void graveyardCastingBlockedPrevents() {
            Card card = createSorcery("Divination");
            card.addSpellEffect(new DrawCardEffect(2));
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.canCastSpellFromZone(
                    gd, card, Zone.GRAVEYARD, PLAYER1_ID)).thenReturn(false);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability, opponentGraveyardFree());

            assertThat(gd.stack).isEmpty();
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
            verifyNoInteractions(permanentRemovalService);
        }

        @Test
        @DisplayName("Card no longer in graveyard logs and does not put on stack")
        void cardNoLongerInGraveyardLogsAndSkips() {
            allowGraveyardCasting();
            Card card = createSorcery("Gone Spell");
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(null);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability, opponentGraveyardFree());

            assertThat(gd.stack).isEmpty();
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("Invalid scope logs and does not cast")
        void invalidScopeLogsAndSkips() {
            allowGraveyardCasting();
            Card card = createSorcery("Tome Scour");
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            // Card is in player1's own graveyard, but scope is OPPONENT_GRAVEYARD
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER1_ID);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability, opponentGraveyardFree());

            assertThat(gd.stack).isEmpty();
            verifyNoInteractions(permanentRemovalService);
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("OPPONENT_GRAVEYARD scope casts a card from an opponent's graveyard through the cast session, free")
        void opponentScopeAcceptsOpponentGraveyard() {
            allowGraveyardCasting();
            Card card = createSorcery("Divination");
            card.addSpellEffect(new DrawCardEffect(2));
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability, opponentGraveyardFree());

            verify(castSessionService).castFromGraveyard(eq(gd), eq(player1), eq(PLAYER2_ID), eq(card.getId()),
                    argThat(cast -> "{0}".equals(cast.replacementManaCost())
                            && cast.faces().equals(java.util.Set.of(SpellFace.CARD))
                            && cast.followUp().notCastDestination()
                            == PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_IN_GRAVEYARD
                            && PLAYER2_ID.equals(cast.followUp().notCastZoneOwnerId())), eq(false));
            verifyNoInteractions(permanentRemovalService);
        }

        @Test
        @DisplayName("CONTROLLERS_GRAVEYARD scope casts a card from the controller's graveyard for its mana cost through the cast session")
        void controllerScopeAcceptsControllerGraveyard() {
            allowGraveyardCasting();
            Card card = createSorcery("Divination");
            card.addSpellEffect(new DrawCardEffect(2));
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER1_ID);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability, controllerGraveyardPaid());

            verify(castSessionService).castFromGraveyard(eq(gd), eq(player1), eq(PLAYER1_ID), eq(card.getId()),
                    argThat(cast -> cast.replacementManaCost() == null), eq(false));
            verify(exileFreeCastQueueSupport, never()).castGraveyardSpellPayingMana(any(), any(), any());
        }

        @Test
        @DisplayName("A paid cast that lets mana be spent as though any type goes to the cast session spending so")
        void anyManaTypePaidCastGoesToTheSession() {
            allowGraveyardCasting();
            Card card = createSorcery("Divination");
            card.addSpellEffect(new DrawCardEffect(2));
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER1_ID);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability,
                    controllerGraveyardPaid().spendingManaOfAnyType());

            verify(castSessionService).castFromGraveyard(eq(gd), eq(player1), eq(PLAYER1_ID), eq(card.getId()),
                    argThat(cast -> cast.anyManaType() && cast.replacementManaCost() == null), eq(false));
            verifyNoInteractions(permanentRemovalService);
        }

        @Test
        @DisplayName("An offer that copies the spells it casts goes to the cast session with the copies")
        void copiesGoToTheSession() {
            allowGraveyardCasting();
            Card card = createSorcery("Divination");
            card.addSpellEffect(new DrawCardEffect(2));
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER1_ID);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability,
                    controllerGraveyardPaid().copyingEach(2));

            verify(castSessionService).castFromGraveyard(eq(gd), eq(player1), eq(PLAYER1_ID), eq(card.getId()),
                    argThat(cast -> cast.followUp().copies() == 2), eq(false));
        }

        @Test
        @DisplayName("An offer's \"exile it instead\" and \"if you do\" go to the cast session with the cast")
        void exileInsteadAndIfYouDoGoToTheSession() {
            allowGraveyardCasting();
            Card card = createSorcery("Divination");
            card.addSpellEffect(new DrawCardEffect(2));
            CardEffect afterCast = new DrawCardEffect(1);
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);
            when(predicateEvaluationService.matchesCardPredicate(same(card), any(CardPredicate.class), any(),
                    any(), any(), any(), any(), any())).thenReturn(true);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability,
                    allGraveyardsFree().exilingInsteadOfGraveyard().ifCast(afterCast));

            verify(castSessionService).castFromGraveyard(eq(gd), eq(player1), eq(PLAYER2_ID), eq(card.getId()),
                    argThat(cast -> cast.exiledInsteadOfGraveyard()
                            && cast.followUp().afterSuccessfulCastEffect() == afterCast), eq(false));
        }

        @Test
        @DisplayName("CONTROLLERS_GRAVEYARD scope rejects card from opponent's graveyard")
        void controllerScopeRejectsOpponentGraveyard() {
            allowGraveyardCasting();
            Card card = createSorcery("Tome Scour");
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability, controllerGraveyardPaid());

            assertThat(gd.stack).isEmpty();
            verifyNoInteractions(permanentRemovalService);
        }

        @Test
        @DisplayName("Left to the legacy cast, a cast that copies its spell puts a non-targeted spell on the stack, cast from the graveyard")
        void nonTargetedSpellPutOnStack() {
            allowGraveyardCasting();
            Card card = createSorcery("Divination");
            leaveToTheLegacyCast(card);
            card.addSpellEffect(new DrawCardEffect(2));
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability, allGraveyardsFree().copyingEach(1));

            verify(permanentRemovalService).removeCardFromGraveyardById(gd, card.getId());
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.SORCERY_SPELL);
            assertThat(gd.stack.getFirst().getCard()).isEqualTo(card);
            StackEntry spell = gd.stack.getFirst();
            verify(spellCastFinalizer).becomesCast(eq(gd), argThat((SpellCastFinalizer.BecomesCast cast) ->
                    cast.entry() == spell && cast.castZone() == Zone.GRAVEYARD));
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
            verifyNoInteractions(castSessionService);
        }

        @Test
        @DisplayName("Left to the legacy cast, a free cast that asks its kicker or how to pay first stops there, the card still in the graveyard")
        void announcementPausesTheCast() {
            allowGraveyardCasting();
            Card card = createSorcery("Divination");
            leaveToTheLegacyCast(card);
            card.addSpellEffect(new DrawCardEffect(2));
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);
            when(freeCastCostAnnouncementSupport.asksBeforeTargets(eq(gd), eq(PLAYER1_ID), eq(card),
                    eq(card.getId()), eq(Zone.GRAVEYARD), any())).thenReturn(true);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability, allGraveyardsFree().copyingEach(1));

            verify(permanentRemovalService, never()).removeCardFromGraveyardById(any(), any());
            assertThat(gd.stack).isEmpty();
            verify(inputCompletionService, never()).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("Left to the legacy cast, a cast that copies each spell hands the cast spell and the copy count to the held-back copies")
        void castWithCopiesHoldsBackTheCopies() {
            allowGraveyardCasting();
            Card card = createSorcery("Divination");
            leaveToTheLegacyCast(card);
            card.addSpellEffect(new DrawCardEffect(2));
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability, allGraveyardsFree().copyingEach(2));

            verify(copySupport).copyGraveyardCastSpell(gd, gd.stack.getFirst(), card, PLAYER1_ID, 2);
        }

        @Test
        @DisplayName("Left to the legacy cast, a free cast that pauses for an additional cost is left to finish as the graveyard cast it is")
        void freeCastPausedForAnAdditionalCostIsRecordedAsAGraveyardCast() {
            allowGraveyardCasting();
            Card card = createSorcery("Divination");
            leaveToTheLegacyCast(card);
            card.addSpellEffect(new DrawCardEffect(2));
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);
            when(exileFreeCastQueueSupport.beginSacrificeCostIfNeeded(eq(gd), any(StackEntry.class)))
                    .thenReturn(true);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability, allGraveyardsFree().copyingEach(2));

            assertThat(gd.stack).isEmpty();
            verifyNoInteractions(copySupport);
            assertThat(gd.pausedGraveyardCasts.get(card.getId())).satisfies(paused -> {
                assertThat(paused.cast().copyCount()).isEqualTo(2);
                assertThat(paused.cast().withoutPayingManaCost()).isTrue();
                assertThat(paused.manaUnpaid()).isFalse();
            });
        }

        @Test
        @DisplayName("Left to the legacy cast, a free cast that pauses after paying its cost increase keeps that payment, to give it back")
        void freeCastPausedAfterPayingItsCostIncreaseKeepsThePayment() {
            allowGraveyardCasting();
            Card card = createSorcery("Divination");
            leaveToTheLegacyCast(card);
            card.addSpellEffect(new DrawCardEffect(2));
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);
            when(exileFreeCastQueueSupport.beginSacrificeCostIfNeeded(eq(gd), any(StackEntry.class)))
                    .thenReturn(true);
            gd.playerManaPools.get(PLAYER1_ID).add(ManaColor.COLORLESS, 1);
            when(freeCastCostIncreaseSupport.payOrAsk(eq(gd), eq(PLAYER1_ID), eq(card), eq(card.getId()),
                    eq(Zone.GRAVEYARD), any())).thenAnswer(invocation -> {
                        gd.playerManaPools.put(PLAYER1_ID, new com.github.laxika.magicalvibes.model.ManaPool());
                        return FreeCastCostIncreaseSupport.Payment.PAID;
                    });

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability, allGraveyardsFree().copyingEach(1));

            assertThat(gd.pausedGraveyardCasts.get(card.getId()).poolBeforeMana().get(ManaColor.COLORLESS))
                    .isEqualTo(1);
        }

        @Test
        @DisplayName("Left to the legacy cast, a free cast that doesn't pause for an additional cost keeps no paused graveyard cast")
        void freeCastNotPausedKeepsNoPausedGraveyardCast() {
            allowGraveyardCasting();
            Card card = createSorcery("Divination");
            leaveToTheLegacyCast(card);
            card.addSpellEffect(new DrawCardEffect(2));
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability, allGraveyardsFree().copyingEach(1));

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.pausedGraveyardCasts).isEmpty();
        }

        @Test
        @DisplayName("Declining puts on the stack the copies held back for earlier casts")
        void decliningFlushesHeldBackCopies() {
            Card card = createSorcery("Tome Scour");
            PendingMayAbility ability = abilityFor(card);

            svc.handleCastCardFromGraveyardChoice(gd, player1, false, ability, opponentGraveyardFree());

            verify(copySupport).flushDeferredGraveyardCastCopies(gd);
        }

        @Test
        @DisplayName("Left to the legacy cast, a non-targeted instant uses INSTANT_SPELL type")
        void nonTargetedInstantUsesInstantType() {
            allowGraveyardCasting();
            Card card = createInstant("Opt");
            leaveToTheLegacyCast(card);
            card.addSpellEffect(new DrawCardEffect(1));
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability, opponentGraveyardFree().copyingEach(1));

            assertThat(gd.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.INSTANT_SPELL);
        }

        @Test
        @DisplayName("A modal double-faced card offered as its back face is cast as that face, judged by it alone")
        void modalBackFaceOfferIsCastAsThatFace() {
            allowGraveyardCasting();
            Card back = createInstant("Revel in Silence");
            back.addSpellEffect(new DrawCardEffect(1));
            Card front = createCreature("Flamescroll Celebrant");
            front.setBackFaceCard(back);
            front.setModalDoubleFaced(true);
            Card backFaceCopy = front.createRuntimeCopyWithFace(back);
            PendingMayAbility ability = abilityFor(backFaceCopy);
            when(gameQueryService.findCardInGraveyardById(gd, front.getId())).thenReturn(front);
            when(gameQueryService.findGraveyardOwnerById(gd, front.getId())).thenReturn(PLAYER2_ID);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability, allGraveyardsFree());

            verify(predicateEvaluationService).matchesCardPredicate(same(backFaceCopy), any(CardPredicate.class),
                    any(), any(), any(), any(), any(), any(), any());
            verify(castSessionService).castFromGraveyard(eq(gd), eq(player1), eq(PLAYER2_ID), eq(front.getId()),
                    argThat(cast -> cast.faces().equals(java.util.Set.of(SpellFace.BACK_FACE))), eq(false));
        }

        @Test
        @DisplayName("Left to the legacy cast, a cast accepted from a round withdraws the round's other offers and makes its next round")
        void castOfferWithdrawsTheRoundAndMakesTheNextOne() {
            allowGraveyardCasting();
            Card card = createSorcery("Divination");
            leaveToTheLegacyCast(card);
            card.addSpellEffect(new DrawCardEffect(2));
            CardEffect nextRound = new DrawCardEffect(1);
            CastCardEffect offer = allGraveyardsFree().copyingEach(1).inChoiceGroup(UUID.randomUUID())
                    .thenOffering(nextRound);
            PendingMayAbility sibling = siblingOffer(offer);
            StackEntry resolving = resolvingEntry();
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, abilityFor(card), offer);

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.pendingMayAbilities).doesNotContain(sibling);
            assertThat(resolving.getEffectsToResolve()).containsExactly(nextRound);
            assertThat(gd.proposedCastOfferRounds).isEmpty();
        }

        @Test
        @DisplayName("A cast accepted from a round is proposed with its next round and handed to the cast session")
        void sessionCastProposesTheRound() {
            allowGraveyardCasting();
            Card card = createSorcery("Divination");
            card.addSpellEffect(new DrawCardEffect(2));
            CastCardEffect offer = allGraveyardsFree().inChoiceGroup(UUID.randomUUID())
                    .thenOffering(new DrawCardEffect(1));
            PendingMayAbility sibling = siblingOffer(offer);
            StackEntry resolving = resolvingEntry();
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, abilityFor(card), offer);

            verify(castSessionService).castFromGraveyard(eq(gd), eq(player1), eq(PLAYER2_ID), eq(card.getId()),
                    any(), eq(false));
            assertThat(gd.proposedCastOfferRounds).containsKey(card.getId());
            assertThat(gd.pendingMayAbilities).containsExactly(sibling);
            assertThat(resolving.getEffectsToResolve()).isEmpty();
        }

        @Test
        @DisplayName("Left to the legacy cast and spending mana as though any type, a cast from a round that pays mana leaves the round's other offers to its graveyard cast")
        void paidCastLeavesTheRoundToItsGraveyardCast() {
            allowGraveyardCasting();
            Card card = createSorcery("Divination");
            leaveToTheLegacyCast(card);
            card.addSpellEffect(new DrawCardEffect(2));
            CastCardEffect offer = controllerGraveyardPaid().spendingManaOfAnyType().inChoiceGroup(UUID.randomUUID())
                    .thenOffering(new DrawCardEffect(1));
            PendingMayAbility sibling = siblingOffer(offer);
            StackEntry resolving = resolvingEntry();
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER1_ID);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, abilityFor(card), offer);

            verify(spellCastingService, never()).paySpellManaCostFromNonHandZone(any(), any(), any(), anyInt(),
                    any(Zone.class), anyBoolean(), any(), any());
            verify(exileFreeCastQueueSupport).castGraveyardSpellPayingMana(eq(gd), any(StackEntry.class), any());
            assertThat(gd.stack).isEmpty();
            assertThat(gd.pendingMayAbilities).containsExactly(sibling);
            assertThat(resolving.getEffectsToResolve()).isEmpty();
        }

        @Test
        @DisplayName("Left to the legacy cast, a cast from a round with no legal target keeps the round's other offers and makes no next round")
        void untargetableCastKeepsTheRound() {
            allowGraveyardCasting();
            Card card = createInstant("Shock");
            leaveToTheLegacyCast(card);
            card.addSpellEffect(DealDamageEffect.toAnyTarget(2));
            CastCardEffect offer = allGraveyardsFree().copyingEach(1).inChoiceGroup(UUID.randomUUID())
                    .thenOffering(new DrawCardEffect(1));
            PendingMayAbility sibling = siblingOffer(offer);
            StackEntry resolving = resolvingEntry();
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);
            when(validTargetService.computeValidTargetsForSpell(any(), any(), any(), any(), any(), any()))
                    .thenReturn(new ValidTargetsResponse(List.of(), List.of(), 1, 1, ""));

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, abilityFor(card), offer);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.pendingMayAbilities).containsExactly(sibling);
            assertThat(resolving.getEffectsToResolve()).isEmpty();
        }

        /** Another card's offer from the same round as {@code offer}, still pending. */
        private PendingMayAbility siblingOffer(CastCardEffect offer) {
            PendingMayAbility sibling = new PendingMayAbility(createSorcery("Tome Scour"), PLAYER1_ID,
                    List.of(offer), GameText.plain("May cast Tome Scour"));
            gd.pendingMayAbilities.add(sibling);
            return sibling;
        }

        /** The ability making the offers, resolving with nothing left after them. */
        private StackEntry resolvingEntry() {
            StackEntry resolving = new StackEntry(StackEntryType.SORCERY_SPELL, createSorcery("Invoke Calamity"),
                    PLAYER1_ID, "Invoke Calamity", new ArrayList<>());
            gd.pendingEffectResolutionEntry = resolving;
            gd.pendingEffectResolutionIndex = 0;
            return resolving;
        }

        @Test
        @DisplayName("Left to the legacy cast, a targeted spell with valid targets begins permanent choice")
        void targetedSpellWithTargetsBeginsChoice() {
            allowGraveyardCasting();
            Card card = createSorcery("Tome Scour");
            leaveToTheLegacyCast(card);
            card.addSpellEffect(new MillEffect(5, Subjects.targetPlayer()));
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability, opponentGraveyardFree().copyingEach(1));

            verify(playerInputService).beginPermanentChoice(eq(gd), eq(PLAYER1_ID), anyList(), anyString());
            verify(inputCompletionService, never()).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("Left to the legacy cast, a targeted spell with no valid targets stays in the graveyard")
        void targetedSpellNoTargetsStaysInGraveyard() {
            allowGraveyardCasting();
            Card card = createInstant("No Targets");
            leaveToTheLegacyCast(card);
            CardEffect permanentOnly = new CardEffect() {
                @Override public TargetSpec targetSpec() { return TargetSpec.benign(TargetPredicates.permanent()); }
            };
            card.addSpellEffect(permanentOnly);
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability, opponentGraveyardFree().copyingEach(1));

            verify(permanentRemovalService, never()).removeCardFromGraveyardById(gd, card.getId());
            verify(graveyardService, never()).addCardToGraveyard(any(), any(), any());
            assertThat(gd.stack).isEmpty();
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("Left to the legacy cast, a player-only targeting spell does not offer permanents as targets (the original bug)")
        void playerOnlyTargetingDoesNotOfferPermanents() {
            allowGraveyardCasting();
            Card card = createSorcery("Tome Scour");
            leaveToTheLegacyCast(card);
            card.addSpellEffect(new MillEffect(5, Subjects.targetPlayer()));
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);

            // Add a creature on the battlefield — should NOT be offered as a target
            Permanent creature = new Permanent(createCreature("Phantom Warrior"));
            gd.playerBattlefields.get(PLAYER1_ID).add(creature);

            svc.handleCastCardFromGraveyardChoice(gd, player1, true, ability, opponentGraveyardFree().copyingEach(1));

            // Verify the target list passed to beginPermanentChoice only contains player IDs
            @SuppressWarnings("unchecked")
            var targetsCaptor = org.mockito.ArgumentCaptor.forClass(List.class);
            verify(playerInputService).beginPermanentChoice(eq(gd), eq(PLAYER1_ID), targetsCaptor.capture(), anyString());

            @SuppressWarnings("unchecked")
            List<UUID> capturedTargets = (List<UUID>) targetsCaptor.getValue();
            assertThat(capturedTargets).containsExactlyInAnyOrder(PLAYER1_ID, PLAYER2_ID);
            assertThat(capturedTargets).doesNotContain(creature.getId());
        }
    }

    @Nested
    @DisplayName("Madness cast with cost increases")
    class MadnessCostIncrease {

        /** An exiled sorcery with convoke, a madness cast the cast session leaves to the legacy cast. */
        private Card exiledSorcery() {
            Card card = createSorcery("Madness Sorcery");
            card.addSpellEffect(new DrawCardEffect(1));
            card.setKeywords(java.util.EnumSet.of(com.github.laxika.magicalvibes.model.Keyword.CONVOKE));
            gd.addToExile(PLAYER1_ID, card);
            when(castingCostService.getCastCostModifier(gd, PLAYER1_ID, card, 0, Zone.EXILE)).thenReturn(1);
            return card;
        }

        private PendingMayAbility madnessOffer(Card card) {
            return new PendingMayAbility(card, PLAYER1_ID, List.of(), GameText.plain("madness"), null, "{0}");
        }

        @Test
        @DisplayName("Left to the legacy cast, a {0} madness cost with a {1} increase pays {1} from the pool")
        void paysTheCostIncrease() {
            Card card = exiledSorcery();
            gd.playerManaPools.get(PLAYER1_ID).add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, 1);

            svc.handleMayCastForMadnessCost(gd, player1, true, madnessOffer(card));

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.playerManaPools.get(PLAYER1_ID).getTotal()).isZero();
            assertThat(gd.findExiledCard(card.getId())).isNull();
        }

        @Test
        @DisplayName("Left to the legacy cast, a {0} madness cost with a {1} increase and an empty pool puts the card into the graveyard")
        void unpayableIncreasePutsCardIntoGraveyard() {
            Card card = exiledSorcery();

            svc.handleMayCastForMadnessCost(gd, player1, true, madnessOffer(card));

            assertThat(gd.stack).isEmpty();
            assertThat(gd.findExiledCard(card.getId())).isNull();
            verify(graveyardService).addCardToGraveyard(gd, PLAYER1_ID, card);
        }

        @Test
        @DisplayName("A madness cast goes to the cast session for its madness cost, into the graveyard if not cast")
        void madnessCastGoesToTheCastSession() {
            Card card = createSorcery("Madness Sorcery");
            card.addSpellEffect(new DrawCardEffect(1));
            gd.addToExile(PLAYER1_ID, card);

            svc.handleMayCastForMadnessCost(gd, player1, true,
                    new PendingMayAbility(card, PLAYER1_ID, List.of(), GameText.plain("madness"), null, "{1}{R}"));

            verify(castSessionService).castDuringResolution(eq(gd), eq(player1), eq(card.getId()),
                    argThat(cast -> "{1}{R}".equals(cast.replacementManaCost()) && cast.castForMadness()
                            && cast.followUp().notCastDestination()
                            == PayFreeCastCostIncreaseEffect.IfNotCast.GRAVEYARD), eq(false));
            assertThat(gd.findExiledCard(card.getId())).isNotNull();
        }
    }

    @Nested
    @DisplayName("Madness cast for a cost containing {X}")
    class MadnessXCost {

        private Card exiledXSorcery() {
            Card card = createSorcery("X Madness Sorcery");
            card.addSpellEffect(new DrawCardEffect(1));
            gd.addToExile(PLAYER1_ID, card);
            return card;
        }

        /** An exiled X sorcery with convoke, which the cast session doesn't cast for a price: the legacy cast does. */
        private Card exiledXConvokeSorcery() {
            Card card = exiledXSorcery();
            card.setKeywords(java.util.EnumSet.of(com.github.laxika.magicalvibes.model.Keyword.CONVOKE));
            return card;
        }

        @Test
        @DisplayName("A madness cost with X goes to the cast session for that cost, which announces X")
        void madnessCostWithXGoesToTheCastSession() {
            Card card = exiledXSorcery();

            svc.handleMayCastForMadnessCost(gd, player1, true, madnessOffer(card));

            verify(castSessionService).castDuringResolution(eq(gd), eq(player1), eq(card.getId()),
                    argThat(cast -> "{X}{B}{B}".equals(cast.replacementManaCost()) && cast.castForMadness()),
                    eq(false));
            verify(interactionHandlerRegistry, never()).begin(any(), any());
        }

        private PendingMayAbility madnessOffer(Card card) {
            return new PendingMayAbility(card, PLAYER1_ID, List.of(), GameText.plain("madness"), null, "{X}{B}{B}");
        }

        private com.github.laxika.magicalvibes.model.VirtualManaPool blackMana(int amount) {
            var pool = new com.github.laxika.magicalvibes.model.VirtualManaPool();
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.BLACK, amount);
            return pool;
        }

        @Test
        @DisplayName("Left to the legacy cast, with an empty pool and untapped sources for the coloured part, accepting prompts for X")
        void untappedSourcesOpenTheXPrompt() {
            Card card = exiledXConvokeSorcery();
            when(potentialManaService.buildManaWindowPool(gd, PLAYER1_ID)).thenReturn(blackMana(3));

            svc.handleMayCastForMadnessCost(gd, player1, true, madnessOffer(card));

            var captor = org.mockito.ArgumentCaptor.forClass(
                    com.github.laxika.magicalvibes.model.PendingInteraction.AlternateCastXValueChoice.class);
            verify(interactionHandlerRegistry).begin(eq(gd), captor.capture());
            assertThat(captor.getValue().maxValue()).isEqualTo(1);
            assertThat(gd.findExiledCard(card.getId())).isNotNull();
        }

        @Test
        @DisplayName("Left to the legacy cast, untapped sources that pay the coloured part with X=0 still open the X prompt")
        void untappedSourcesPayingOnlyXZeroOpenTheXPrompt() {
            Card card = exiledXConvokeSorcery();
            when(potentialManaService.buildManaWindowPool(gd, PLAYER1_ID)).thenReturn(blackMana(2));

            svc.handleMayCastForMadnessCost(gd, player1, true, madnessOffer(card));

            var captor = org.mockito.ArgumentCaptor.forClass(
                    com.github.laxika.magicalvibes.model.PendingInteraction.AlternateCastXValueChoice.class);
            verify(interactionHandlerRegistry).begin(eq(gd), captor.capture());
            assertThat(captor.getValue().maxValue()).isZero();
        }

        @Test
        @DisplayName("Left to the legacy cast, a {1} increase the floating {B}{B} can't cover puts the card into the graveyard")
        void unpayableIncreasePutsCardIntoGraveyard() {
            Card card = exiledXConvokeSorcery();
            when(castingCostService.getCastCostModifier(gd, PLAYER1_ID, card, 0, Zone.EXILE)).thenReturn(1);
            gd.playerManaPools.put(PLAYER1_ID, blackMana(2));
            when(potentialManaService.buildManaWindowPool(gd, PLAYER1_ID)).thenReturn(blackMana(2));

            svc.handleMayCastForMadnessCost(gd, player1, true, madnessOffer(card));

            verify(interactionHandlerRegistry, never()).begin(any(), any());
            assertThat(gd.findExiledCard(card.getId())).isNull();
            verify(graveyardService).addCardToGraveyard(gd, PLAYER1_ID, card);
            assertThat(gd.playerManaPools.get(PLAYER1_ID).getTotal()).isEqualTo(2);
        }

        @Test
        @DisplayName("An announced X that even untapped sources can't pay puts the card into the graveyard")
        void unpayableAnnouncementPutsCardIntoGraveyard() {
            Card card = exiledXSorcery();
            gd.playerManaPools.put(PLAYER1_ID, blackMana(2));
            when(potentialManaService.buildManaWindowPool(gd, PLAYER1_ID)).thenReturn(blackMana(2));

            svc.completeAlternateCastXChoice(gd, player1,
                    new com.github.laxika.magicalvibes.model.PendingInteraction.AlternateCastXValueChoice(
                            PLAYER1_ID, card.getId(), "{X}{B}{B}", 2, "prompt", card.getName(), "madness"),
                    2);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.findExiledCard(card.getId())).isNull();
            verify(graveyardService).addCardToGraveyard(gd, PLAYER1_ID, card);
        }
    }

    @Nested
    @DisplayName("Miracle cast for a cost containing {X}")
    class MiracleXCost {

        private Card entreat() {
            Card card = createSorcery("Entreat the Angels");
            card.setManaCost("XXWWW");
            gd.playerHands.get(PLAYER1_ID).add(card);
            return card;
        }

        private com.github.laxika.magicalvibes.model.VirtualManaPool poolWith(int white, int colorless) {
            var pool = new com.github.laxika.magicalvibes.model.VirtualManaPool();
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.WHITE, white);
            pool.add(com.github.laxika.magicalvibes.model.ManaColor.COLORLESS, colorless);
            return pool;
        }

        @Test
        @DisplayName("A miracle cost without X casts the card from hand through the cast session for that cost")
        void miracleCostWithoutXGoesToTheCastSession() {
            Card card = createSorcery("Temporal Mastery");
            card.addSpellEffect(new DrawCardEffect(1));
            gd.playerHands.get(PLAYER1_ID).add(card);

            svc.handleMayCastForMiracleCost(gd, player1, true,
                    new PendingMayAbility(card, PLAYER1_ID, List.of(), GameText.plain("miracle"), null, "{1}{U}"));

            verify(castSessionService).castFromHand(eq(gd), eq(player1), eq(PLAYER1_ID), eq(card.getId()),
                    argThat(cast -> "{1}{U}".equals(cast.replacementManaCost()) && cast.ownAlternativeCost()
                            && cast.followUp().notCastDestination() == PayFreeCastCostIncreaseEffect.IfNotCast.HAND),
                    eq(false));
            assertThat(gd.playerHands.get(PLAYER1_ID)).contains(card);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("A miracle cost with X goes to the cast session for that cost, which announces X")
        void miracleCostWithXGoesToTheCastSession() {
            Card card = entreat();

            svc.handleMayCastForMiracleCost(gd, player1, true,
                    new PendingMayAbility(card, PLAYER1_ID, List.of(), GameText.plain("miracle"), null, "{X}{W}{W}"));

            verify(castSessionService).castFromHand(eq(gd), eq(player1), eq(PLAYER1_ID), eq(card.getId()),
                    argThat(cast -> "{X}{W}{W}".equals(cast.replacementManaCost()) && cast.ownAlternativeCost()),
                    eq(false));
        }

        @Test
        @DisplayName("With an X reduction, left to the legacy cast, accepting the cast prompts for X instead of paying immediately")
        void acceptingPromptsForX() {
            Card card = entreat();
            gd.playerManaPools.put(PLAYER1_ID, poolWith(2, 2));
            when(potentialManaService.buildManaWindowPool(gd, PLAYER1_ID)).thenReturn(poolWith(2, 2));

            svc.handleMayCastForMiracleCost(gd, player1, true,
                    new PendingMayAbility(card, PLAYER1_ID, List.of(new MayCastForMiracleCostEffect(1)),
                            GameText.plain("miracle"), null, "{X}{W}{W}"));

            verifyNoInteractions(castSessionService);

            var captor = org.mockito.ArgumentCaptor.forClass(
                    com.github.laxika.magicalvibes.model.PendingInteraction.AlternateCastXValueChoice.class);
            verify(interactionHandlerRegistry).begin(eq(gd), captor.capture());
            // Four mana pay {W}{W} and X 2, and the reduction one more.
            assertThat(captor.getValue().maxValue()).isEqualTo(3);
            assertThat(captor.getValue().cardId()).isEqualTo(card.getId());
            // Nothing paid yet — X is announced first (CR 601.2b).
            assertThat(gd.playerManaPools.get(PLAYER1_ID).getTotal()).isEqualTo(4);
            assertThat(gd.playerHands.get(PLAYER1_ID)).contains(card);
        }

        @Test
        @DisplayName("Announcing X charges the cost and puts the spell on the stack carrying X")
        void announcingXCastsWithThatX() {
            Card card = entreat();
            gd.playerManaPools.put(PLAYER1_ID, poolWith(2, 2));

            svc.completeAlternateCastXChoice(gd, player1,
                    new com.github.laxika.magicalvibes.model.PendingInteraction.AlternateCastXValueChoice(
                            PLAYER1_ID, card.getId(), "{X}{W}{W}", 2, "prompt", card.getName(), "miracle"),
                    2);

            assertThat(gd.playerHands.get(PLAYER1_ID)).doesNotContain(card);
            assertThat(gd.stack).hasSize(1);
            assertThat(gd.stack.getFirst().getXValue()).isEqualTo(2);
            assertThat(gd.playerManaPools.get(PLAYER1_ID).getTotal()).isZero();
        }

        @Test
        @DisplayName("An unpayable announcement with no untapped sources abandons the cast")
        void unpayableAnnouncementAbandonsTheCast() {
            Card card = entreat();
            gd.playerManaPools.put(PLAYER1_ID, poolWith(2, 0));
            when(potentialManaService.buildManaWindowPool(gd, PLAYER1_ID)).thenReturn(poolWith(2, 0));

            svc.completeAlternateCastXChoice(gd, player1,
                    new com.github.laxika.magicalvibes.model.PendingInteraction.AlternateCastXValueChoice(
                            PLAYER1_ID, card.getId(), "{X}{W}{W}", 2, "prompt", card.getName(), "miracle"),
                    2);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerHands.get(PLAYER1_ID)).contains(card);
            assertThat(gd.playerManaPools.get(PLAYER1_ID).getTotal()).isEqualTo(2);
            verify(interactionHandlerRegistry, never()).begin(any(), any());
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("Announcing X for a spell with no legal target pays nothing and leaves the card in hand")
        void announcingXWithoutLegalTargetPaysNothing() {
            Card card = createSorcery("Permanent Bolt");
            card.setManaCost("XR");
            card.addSpellEffect(new CardEffect() {
                @Override public TargetSpec targetSpec() { return TargetSpec.benign(TargetPredicates.permanent()); }
            });
            gd.playerHands.get(PLAYER1_ID).add(card);
            gd.playerManaPools.put(PLAYER1_ID, poolWith(2, 2));

            svc.completeAlternateCastXChoice(gd, player1,
                    new com.github.laxika.magicalvibes.model.PendingInteraction.AlternateCastXValueChoice(
                            PLAYER1_ID, card.getId(), "{X}{W}", 2, "prompt", card.getName(), "miracle"),
                    2);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerHands.get(PLAYER1_ID)).containsExactly(card);
            assertThat(gd.playerManaPools.get(PLAYER1_ID).getTotal()).isEqualTo(4);
            verify(playerInputService, never()).beginPermanentChoice(any(), any(), anyList(), anyString());
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("Announcing X for a targeted spell asks for its target and leaves the cost to be paid after it")
        void announcingXForATargetedSpellPaysAfterTheTarget() {
            Card card = createSorcery("X Mill");
            card.setManaCost("XU");
            card.addSpellEffect(new MillEffect(5, Subjects.targetPlayer()));
            gd.playerHands.get(PLAYER1_ID).add(card);
            gd.playerManaPools.put(PLAYER1_ID, poolWith(2, 2));

            svc.completeAlternateCastXChoice(gd, player1,
                    new com.github.laxika.magicalvibes.model.PendingInteraction.AlternateCastXValueChoice(
                            PLAYER1_ID, card.getId(), "{X}{W}", 2, "prompt", card.getName(), "miracle"),
                    2);

            verify(playerInputService).beginPermanentChoice(eq(gd), eq(PLAYER1_ID), anyList(), anyString());
            assertThat(gd.playerManaPools.get(PLAYER1_ID).getTotal()).isEqualTo(4);
            assertThat(gd.alternativeCostPaymentsAfterTargets.get(card.getId())).satisfies(payment -> {
                assertThat(payment.manaCost()).isEqualTo("{X}{W}");
                assertThat(payment.xValue()).isEqualTo(2);
                assertThat(payment.zone()).isEqualTo(Zone.HAND);
            });
        }
    }

    @Nested
    @DisplayName("Casting a revealed card held outside every zone without paying its mana cost")
    class RevealedFreeCast {

        @Test
        @DisplayName("A scrycast card goes to the cast session, into the graveyard if not cast")
        void scrycastCardGoesToTheCastSession() {
            Card card = createSorcery("Revealed Spell");
            card.addSpellEffect(new DrawCardEffect(1));

            svc.castRevealedCardWithoutPaying(gd, player1, card, PLAYER1_ID, null, true);

            verify(castSessionService).castRevealed(eq(gd), eq(player1), eq(PLAYER1_ID), eq(card),
                    argThat(cast -> "{0}".equals(cast.replacementManaCost())
                            && cast.followUp().notCastDestination() == PayFreeCastCostIncreaseEffect.IfNotCast.GRAVEYARD
                            && cast.followUp().heldCards().equals(List.of(card))), eq(true));
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("A rippled card goes to the cast session holding the rest, which go to the bottom with it if not cast")
        void rippledCardHoldsTheRest() {
            Card card = createSorcery("Rippled Spell");
            card.addSpellEffect(new DrawCardEffect(1));
            Card rest = createArtifact("Revealed Rock");

            svc.castRevealedCardWithoutPaying(gd, player1, card, PLAYER1_ID, List.of(rest), true);

            verify(castSessionService).castRevealed(eq(gd), eq(player1), eq(PLAYER1_ID), eq(card),
                    argThat(cast -> cast.followUp().notCastDestination()
                            == PayFreeCastCostIncreaseEffect.IfNotCast.LIBRARY_BOTTOM
                            && cast.followUp().heldCards().equals(List.of(rest, card))), eq(true));
            verifyNoInteractions(interactionHandlerRegistry);
        }
    }

    @Nested
    @DisplayName("Casting a commander from the command zone without paying its mana cost")
    class CommanderFreeCast {

        @Test
        @DisplayName("The commander goes to the cast session for free, staying in the command zone if not cast")
        void commanderGoesToTheCastSession() {
            Card commander = createArtifact("Commander Golem");
            gd.playerCommandZones.put(PLAYER1_ID, new ArrayList<>(List.of(commander)));

            boolean cast = svc.castCommanderThroughSession(gd, player1, commander,
                    MayCastCommanderFromCommandZoneWithoutPayingManaCostEffect.class);

            assertThat(cast).isTrue();
            verify(castSessionService).castFromCommandZone(eq(gd), eq(player1), eq(commander.getId()),
                    argThat(resolution -> "{0}".equals(resolution.replacementManaCost())
                            && resolution.followUp().notCastDestination()
                            == PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_IN_COMMAND_ZONE
                            && PLAYER1_ID.equals(resolution.followUp().notCastZoneOwnerId())), eq(false));
            assertThat(gd.proposedCastOfferRounds).containsKey(commander.getId());
            assertThat(gd.playerCommandZones.get(PLAYER1_ID)).containsExactly(commander);
        }
    }

    @Nested
    @DisplayName("Casting a card from outside the game without paying its mana cost")
    class OutsideGameFreeCast {

        private Card sideboardCard(UUID ownerId) {
            Card card = createSorcery("Sideboard Spell");
            card.addSpellEffect(new DrawCardEffect(1));
            gd.playerSideboards.put(ownerId, new ArrayList<>(List.of(card)));
            when(gameQueryService.canCastSpellFromZone(gd, card, Zone.OUTSIDE_GAME, PLAYER1_ID)).thenReturn(true);
            return card;
        }

        @Test
        @DisplayName("A card from the caster's own sideboard goes to the cast session, staying outside the game if not cast")
        void ownSideboardCardGoesToTheCastSession() {
            Card card = sideboardCard(PLAYER1_ID);

            svc.handleCastFromSideboardWithoutPayingManaCost(gd, player1, true, abilityFor(card), PLAYER1_ID);

            verify(castSessionService).castFromSideboard(eq(gd), eq(player1), eq(PLAYER1_ID), eq(card.getId()),
                    argThat(cast -> "{0}".equals(cast.replacementManaCost())
                            && cast.followUp().notCastDestination()
                            == PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_OUTSIDE_GAME), eq(false));
            assertThat(gd.proposedCastOfferRounds).containsKey(card.getId());
            assertThat(gd.playerSideboards.get(PLAYER1_ID)).containsExactly(card);
        }

        @Test
        @DisplayName("A card from another player's sideboard goes to the cast session for that sideboard, staying there if not cast")
        void otherPlayersSideboardCardGoesToTheCastSession() {
            Card card = sideboardCard(PLAYER2_ID);

            svc.handleCastFromSideboardWithoutPayingManaCost(gd, player1, true, abilityFor(card), PLAYER2_ID);

            verify(castSessionService).castFromSideboard(eq(gd), eq(player1), eq(PLAYER2_ID), eq(card.getId()),
                    argThat(cast -> "{0}".equals(cast.replacementManaCost())
                            && cast.followUp().notCastDestination()
                            == PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_OUTSIDE_GAME
                            && PLAYER2_ID.equals(cast.followUp().notCastZoneOwnerId())), eq(false));
            assertThat(gd.stack).isEmpty();
            assertThat(gd.playerSideboards.get(PLAYER2_ID)).containsExactly(card);
        }
    }

    @Nested
    @DisplayName("Casting a card from a specific graveyard")
    class SpecificGraveyardCast {

        @Test
        @DisplayName("Casts an opponent's spell for free through the cast session, exiled instead of put into a graveyard")
        void castsOpponentSpellWithExileReplacement() {
            Card card = createSorcery("Borrowed Spell");
            card.addSpellEffect(new DrawCardEffect(1));
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.canCastSpellFromZone(gd, card, Zone.GRAVEYARD, PLAYER1_ID)).thenReturn(true);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);
            when(exileFreeCastQueueSupport.preparedCastCostsPayable(gd, PLAYER1_ID, card)).thenReturn(true);

            svc.handleCastFromSpecificGraveyardChoice(gd, player1, true, ability, PLAYER2_ID);

            verify(castSessionService).castFromGraveyard(eq(gd), eq(player1), eq(PLAYER2_ID), eq(card.getId()),
                    argThat(cast -> cast.exiledInsteadOfGraveyard()
                            && "{0}".equals(cast.replacementManaCost())
                            && cast.faces().equals(java.util.Set.of(SpellFace.CARD))
                            && cast.followUp().notCastDestination()
                            == PayFreeCastCostIncreaseEffect.IfNotCast.STAYS_IN_GRAVEYARD
                            && PLAYER2_ID.equals(cast.followUp().notCastZoneOwnerId())), eq(false));
            verifyNoInteractions(permanentRemovalService);
            assertThat(gd.stack).isEmpty();
        }

        @Test
        @DisplayName("A spell whose additional cost the cast session can't have paid is left to the legacy cast")
        void unpayableAdditionalCostStaysOnTheLegacyCast() {
            Card card = createSorcery("Borrowed Spell");
            card.addSpellEffect(new DrawCardEffect(1));
            PendingMayAbility ability = abilityFor(card);
            when(gameQueryService.canCastSpellFromZone(gd, card, Zone.GRAVEYARD, PLAYER1_ID)).thenReturn(true);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER2_ID);
            when(exileFreeCastQueueSupport.preparedCastCostsPayable(gd, PLAYER1_ID, card)).thenReturn(true);
            when(additionalSpellCostService.satisfiableForGraveyardCast(gd, PLAYER1_ID, card)).thenReturn(false);

            svc.handleCastFromSpecificGraveyardChoice(gd, player1, true, ability, PLAYER2_ID);

            verifyNoInteractions(castSessionService);
            assertThat(gd.stack).singleElement().satisfies(entry -> {
                assertThat(entry.isExileInsteadOfGraveyard()).isTrue();
                assertThat(entry.getOwnerIdOverride()).isEqualTo(PLAYER2_ID);
                assertThat(entry.getSourceZone()).isEqualTo(Zone.GRAVEYARD);
            });
            verify(permanentRemovalService).removeCardFromGraveyardById(gd, card.getId());
        }
    }

    @Nested
    @DisplayName("Playing a graveyard card from an offer that withdraws the other offers")
    class GraveyardPlayWithdrawingOffers {

        @Test
        @DisplayName("Its spell goes to the cast session with the round proposed, the other offers kept until it is cast")
        void castWithdrawsTheOtherOffers() {
            Card card = createSorcery("Borrowed Spell");
            card.addSpellEffect(new DrawCardEffect(1));
            PendingMayAbility other = otherOffer();
            allowPlaying(card);

            svc.handlePlayFromGraveyardChoice(gd, player1, true, abilityFor(card),
                    new PlayTargetCardFromGraveyardWithoutPayingManaCostEffect(null), pending -> pending == other);

            verify(castSessionService).castFromGraveyard(eq(gd), eq(player1), eq(PLAYER1_ID), eq(card.getId()),
                    argThat(cast -> !cast.exiledInsteadOfGraveyard()), eq(false));
            assertThat(gd.proposedCastOfferRounds).containsKey(card.getId());
            assertThat(gd.pendingMayAbilities).containsExactly(other);
        }

        @Test
        @DisplayName("A land played from the graveyard counts among the lands played this turn")
        void landPlayedFromGraveyardIsRecordedAsPlayed() {
            Card land = createLand("Forest");
            when(gameQueryService.findCardInGraveyardById(gd, land.getId())).thenReturn(land);
            when(gameQueryService.findGraveyardOwnerById(gd, land.getId())).thenReturn(PLAYER1_ID);
            when(spellCastingService.canPlayLandForMadness(gd, PLAYER1_ID, land)).thenReturn(true);

            svc.handlePlayFromGraveyardChoice(gd, player1, true, abilityFor(land),
                    new PlayTargetCardFromGraveyardWithoutPayingManaCostEffect(null), null);

            verify(battlefieldEntryService).putPermanentOntoBattlefield(eq(gd), eq(PLAYER1_ID), any(Permanent.class));
            assertThat(gd.landsPlayedThisTurn(PLAYER1_ID)).isEqualTo(1);
            assertThat(gd.landCardsPlayedThisTurn(PLAYER1_ID)).containsExactly(land);
        }

        @Test
        @DisplayName("Left to the legacy cast, a spell with no legal target stays in the graveyard and keeps the other offers")
        void untargetableCastKeepsTheOtherOffers() {
            Card card = createInstant("Shock");
            card.addSpellEffect(DealDamageEffect.toAnyTarget(2));
            PendingMayAbility other = otherOffer();
            allowPlaying(card);
            when(additionalSpellCostService.satisfiableForGraveyardCast(gd, PLAYER1_ID, card)).thenReturn(false);
            when(validTargetService.computeValidTargetsForSpell(any(), any(), any(), any(), any(), any()))
                    .thenReturn(new ValidTargetsResponse(List.of(), List.of(), 1, 1, ""));

            svc.handlePlayFromGraveyardChoice(gd, player1, true, abilityFor(card),
                    new PlayTargetCardFromGraveyardWithoutPayingManaCostEffect(null), pending -> pending == other);

            assertThat(gd.stack).isEmpty();
            assertThat(gd.pendingMayAbilities).containsExactly(other);
            assertThat(gd.proposedCastOfferRounds).isEmpty();
        }

        private void allowPlaying(Card card) {
            when(gameQueryService.canCastSpellFromZone(gd, card, Zone.GRAVEYARD, PLAYER1_ID)).thenReturn(true);
            when(gameQueryService.findCardInGraveyardById(gd, card.getId())).thenReturn(card);
            when(gameQueryService.findGraveyardOwnerById(gd, card.getId())).thenReturn(PLAYER1_ID);
            when(exileFreeCastQueueSupport.preparedCastCostsPayable(gd, PLAYER1_ID, card)).thenReturn(true);
        }

        /** Another pending offer the accepted one withdraws once its spell is cast. */
        private PendingMayAbility otherOffer() {
            PendingMayAbility other = new PendingMayAbility(createSorcery("Tome Scour"), PLAYER1_ID,
                    List.of(new PlayTargetCardFromGraveyardWithoutPayingManaCostEffect(null)),
                    GameText.plain("May cast Tome Scour"));
            gd.pendingMayAbilities.add(other);
            return other;
        }
    }

    @Nested
    @DisplayName("Casting a hand card without paying its mana cost")
    class HandFreeCast {

        @Test
        @DisplayName("An accepted card in another player's hand is cast from that hand through the cast session")
        void castFromAnotherPlayersHandGoesThroughTheSession() {
            Card creature = createCreature("Borrowed Bear");
            creature.setOwnerId(PLAYER2_ID);
            gd.playerHands.get(PLAYER2_ID).add(creature);
            when(castingPermissionService.canCastWithCastCondition(gd, PLAYER1_ID, creature)).thenReturn(true);

            svc.handleMayCastFromHandWithoutPaying(gd, player1, true, new PendingMayAbility(creature, PLAYER1_ID,
                    List.of(new MayCastFromHandWithoutPayingManaCostEffect(false)), GameText.plain("Cast it?")));

            verify(castSessionService).castFromHand(eq(gd), eq(player1), eq(PLAYER2_ID), eq(creature.getId()),
                    argThat(cast -> "{0}".equals(cast.replacementManaCost())
                            && cast.faces().equals(java.util.Set.of(SpellFace.CARD))
                            && cast.followUp().notCastDestination() == PayFreeCastCostIncreaseEffect.IfNotCast.HAND
                            && PLAYER2_ID.equals(cast.followUp().notCastZoneOwnerId())), eq(false));
            assertThat(gd.playerHands.get(PLAYER2_ID)).containsExactly(creature);
        }

        @Test
        @DisplayName("An accepted card offered for {N} is cast from the caster's hand for {N} through the cast session")
        void castForGenericManaGoesThroughTheSession() {
            Card creature = createCreature("Own Bear");
            creature.setOwnerId(PLAYER1_ID);
            gd.playerHands.get(PLAYER1_ID).add(creature);
            when(castingPermissionService.canCastWithCastCondition(gd, PLAYER1_ID, creature)).thenReturn(true);

            svc.handleMayCastFromHandWithoutPaying(gd, player1, true, new PendingMayAbility(creature, PLAYER1_ID,
                    List.of(new MayCastFromHandWithoutPayingManaCostEffect(false).payingRatherThanManaCost(2)),
                    GameText.plain("Cast it?")));

            verify(castSessionService).castFromHand(eq(gd), eq(player1), eq(PLAYER1_ID), eq(creature.getId()),
                    argThat(cast -> "{2}".equals(cast.replacementManaCost())), eq(false));
        }

        @Test
        @DisplayName("An offer's \"if you don't\" and \"if you do\" go to the cast session as the cast's follow-up")
        void offerFollowUpsGoToTheSession() {
            Card creature = createCreature("Followed Bear");
            creature.setOwnerId(PLAYER1_ID);
            gd.playerHands.get(PLAYER1_ID).add(creature);
            when(castingPermissionService.canCastWithCastCondition(gd, PLAYER1_ID, creature)).thenReturn(true);
            CardEffect declineEffect = new DrawCardEffect(1);
            CardEffect afterCast = new DrawCardEffect(2);
            UUID sourcePermanentId = UUID.randomUUID();

            svc.handleMayCastFromHandWithoutPaying(gd, player1, true, new PendingMayAbility(creature, PLAYER1_ID,
                    List.of(new MayCastFromHandWithoutPayingManaCostEffect(false, null, declineEffect, false,
                            afterCast)), GameText.plain("Cast it?"), null, null, sourcePermanentId));

            verify(castSessionService).castFromHand(eq(gd), eq(player1), eq(PLAYER1_ID), eq(creature.getId()),
                    argThat(cast -> cast.followUp().ifNotCastEffect() == declineEffect
                            && cast.followUp().afterSuccessfulCastEffect() == afterCast
                            && sourcePermanentId.equals(cast.followUp().sourcePermanentId())), eq(false));
        }

        @Test
        @DisplayName("A modal double-faced card offered as its back face is cast as that face of the card in hand")
        void modalBackFaceOfferMovesTheCardItself() {
            Card back = createInstant("Revel in Silence");
            back.addSpellEffect(new DrawCardEffect(1));
            Card front = createCreature("Flamescroll Celebrant");
            front.setBackFaceCard(back);
            front.setModalDoubleFaced(true);
            front.setOwnerId(PLAYER1_ID);
            gd.playerHands.get(PLAYER1_ID).add(front);
            Card backFaceCopy = front.createRuntimeCopyWithFace(back);
            when(castingPermissionService.canCastWithCastCondition(gd, PLAYER1_ID, backFaceCopy)).thenReturn(true);

            svc.handleMayCastFromHandWithoutPaying(gd, player1, true, new PendingMayAbility(backFaceCopy,
                    PLAYER1_ID, List.of(new MayCastFromHandWithoutPayingManaCostEffect(false)),
                    GameText.plain("Cast it?")));

            verify(castSessionService).castFromHand(eq(gd), eq(player1), eq(PLAYER1_ID), eq(front.getId()),
                    argThat(cast -> cast.faces().equals(java.util.Set.of(SpellFace.BACK_FACE))), eq(false));
        }

        @Test
        @DisplayName("Left to the legacy cast, a card exiled as its spell resolves pays its cost increases on a {0} cost before it is cast")
        void nonSplitCardPaysCostIncreasesOnAZeroCost() {
            Card creature = createCreature("Taxed Bear");
            leaveToTheLegacyCast(creature);
            creature.setOwnerId(PLAYER1_ID);
            gd.playerHands.get(PLAYER1_ID).add(creature);
            when(castingPermissionService.canCastWithCastCondition(gd, PLAYER1_ID, creature)).thenReturn(true);

            svc.handleMayCastFromHandWithoutPaying(gd, player1, true, new PendingMayAbility(creature, PLAYER1_ID,
                    List.of(new MayCastFromHandWithoutPayingManaCostEffect(false, true)), GameText.plain("Cast it?")));

            verify(spellCastingService).paySpellManaCost(eq(gd), eq(PLAYER1_ID),
                    argThat(card -> "{0}".equals(card.getManaCost())), eq(0), anyList());
        }

        @Test
        @DisplayName("Left to the legacy cast, a targeted card exiled as it resolves leaves its cost increases to its target, which may ask for mana")
        void targetedCardPaysCostIncreasesAfterItsTarget() {
            Card instant = createInstant("Taxed Mill");
            leaveToTheLegacyCast(instant);
            instant.setOwnerId(PLAYER1_ID);
            instant.addSpellEffect(new MillEffect(5, Subjects.targetPlayer()));
            gd.playerHands.get(PLAYER1_ID).add(instant);
            when(castingPermissionService.canCastWithCastCondition(gd, PLAYER1_ID, instant)).thenReturn(true);
            when(freeCastCostIncreaseSupport.payOrDefer(eq(gd), eq(PLAYER1_ID), eq(instant), eq(instant.getId()),
                    eq(Zone.HAND), any())).thenReturn(FreeCastCostIncreaseSupport.Payment.DEFERRED);

            svc.handleMayCastFromHandWithoutPaying(gd, player1, true, new PendingMayAbility(instant, PLAYER1_ID,
                    List.of(new MayCastFromHandWithoutPayingManaCostEffect(false, true)), GameText.plain("Cast it?")));

            verify(freeCastCostIncreaseSupport).payOrDefer(eq(gd), eq(PLAYER1_ID), eq(instant), eq(instant.getId()),
                    eq(Zone.HAND), argThat(paused -> paused instanceof PayFreeCastCostIncreaseEffect.HandOfferCast
                            && paused.baseGenericCost() == 0));
            verify(playerInputService).beginPermanentChoice(eq(gd), eq(PLAYER1_ID), anyList(), anyString());
            verify(spellCastingService, never()).paySpellManaCost(any(), any(), any(), anyInt(), anyList());
            assertThat(gd.alternativeCostPaymentsAfterTargets).doesNotContainKey(instant.getId());
        }

        @Test
        @DisplayName("Left to the legacy cast, a targeted card exiled as it resolves whose cost increases can't be paid isn't cast and stays in hand")
        void targetedCardWithUnpayableCostIncreasesStaysInHand() {
            Card instant = createInstant("Unpaid Taxed Mill");
            leaveToTheLegacyCast(instant);
            instant.setOwnerId(PLAYER1_ID);
            instant.addSpellEffect(new MillEffect(5, Subjects.targetPlayer()));
            gd.playerHands.get(PLAYER1_ID).add(instant);
            when(castingPermissionService.canCastWithCastCondition(gd, PLAYER1_ID, instant)).thenReturn(true);
            when(freeCastCostIncreaseSupport.payOrDefer(eq(gd), eq(PLAYER1_ID), eq(instant), eq(instant.getId()),
                    eq(Zone.HAND), any())).thenReturn(FreeCastCostIncreaseSupport.Payment.UNPAYABLE);

            svc.handleMayCastFromHandWithoutPaying(gd, player1, true, new PendingMayAbility(instant, PLAYER1_ID,
                    List.of(new MayCastFromHandWithoutPayingManaCostEffect(false, true)), GameText.plain("Cast it?")));

            assertThat(gd.playerHands.get(PLAYER1_ID)).containsExactly(instant);
            verify(playerInputService, never()).beginPermanentChoice(any(), any(), anyList(), anyString());
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("Left to the legacy cast, a targeted card exiled as it resolves, offered for {N}, leaves the {N} to its target choice")
        void targetedCardLeavesItsGenericCostToItsTargetChoice() {
            Card instant = createInstant("Paid Mill");
            leaveToTheLegacyCast(instant);
            instant.setOwnerId(PLAYER1_ID);
            instant.addSpellEffect(new MillEffect(5, Subjects.targetPlayer()));
            gd.playerHands.get(PLAYER1_ID).add(instant);
            when(castingPermissionService.canCastWithCastCondition(gd, PLAYER1_ID, instant)).thenReturn(true);
            when(freeCastCostIncreaseSupport.payOrDefer(eq(gd), eq(PLAYER1_ID), eq(instant), eq(instant.getId()),
                    eq(Zone.HAND), any())).thenReturn(FreeCastCostIncreaseSupport.Payment.DEFERRED);

            svc.handleMayCastFromHandWithoutPaying(gd, player1, true, new PendingMayAbility(instant, PLAYER1_ID,
                    List.of(new MayCastFromHandWithoutPayingManaCostEffect(false, true).payingRatherThanManaCost(2)),
                    GameText.plain("Cast it?")));

            verify(freeCastCostIncreaseSupport).payOrDefer(eq(gd), eq(PLAYER1_ID), eq(instant), eq(instant.getId()),
                    eq(Zone.HAND), argThat(paused -> paused instanceof PayFreeCastCostIncreaseEffect.HandOfferCast
                            && paused.baseGenericCost() == 2));
            verify(freeCastCostIncreaseSupport, never()).payOrAsk(any(), any(), any(), any(), any(), any());
            verify(playerInputService).beginPermanentChoice(eq(gd), eq(PLAYER1_ID), anyList(), anyString());
            assertThat(gd.alternativeCostPaymentsAfterTargets).doesNotContainKey(instant.getId());
        }

        @Test
        @DisplayName("Left to the legacy cast, a targeted card exiled as it resolves, offered for {N} it can't pay, isn't cast and stays in hand")
        void targetedCardWithUnpayableGenericCostStaysInHand() {
            Card instant = createInstant("Unpaid Mill");
            leaveToTheLegacyCast(instant);
            instant.setOwnerId(PLAYER1_ID);
            instant.addSpellEffect(new MillEffect(5, Subjects.targetPlayer()));
            gd.playerHands.get(PLAYER1_ID).add(instant);
            when(castingPermissionService.canCastWithCastCondition(gd, PLAYER1_ID, instant)).thenReturn(true);
            when(freeCastCostIncreaseSupport.payOrDefer(eq(gd), eq(PLAYER1_ID), eq(instant), eq(instant.getId()),
                    eq(Zone.HAND), any())).thenReturn(FreeCastCostIncreaseSupport.Payment.UNPAYABLE);

            svc.handleMayCastFromHandWithoutPaying(gd, player1, true, new PendingMayAbility(instant, PLAYER1_ID,
                    List.of(new MayCastFromHandWithoutPayingManaCostEffect(false, true).payingRatherThanManaCost(2)),
                    GameText.plain("Cast it?")));

            assertThat(gd.playerHands.get(PLAYER1_ID)).containsExactly(instant);
            verify(playerInputService, never()).beginPermanentChoice(any(), any(), anyList(), anyString());
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("A {N} left unpaid after the target puts the card back in its owner's hand and declines the offer")
        void unpaidGenericCostAfterTheTargetReturnsTheCard() {
            Card instant = createInstant("Returned Mill");
            instant.setOwnerId(PLAYER1_ID);
            CardEffect declineEffect = new DrawCardEffect(1);
            PendingMayAbility offer = new PendingMayAbility(instant, PLAYER1_ID,
                    List.of(new MayCastFromHandWithoutPayingManaCostEffect(false, null, declineEffect)
                            .payingRatherThanManaCost(2)),
                    GameText.plain("Cast it?"));
            StackEntry resolving = resolvingEntry();

            svc.declineHandOfferAfterTargets(gd, player1, new PayFreeCastCostIncreaseEffect.HandOfferCast(offer, 2),
                    new PermanentChoiceContext.HandCastSpellTarget(instant, PLAYER1_ID, List.of(),
                            StackEntryType.INSTANT_SPELL, 0, false, false, Zone.HAND, null, null, null), false);

            assertThat(gd.playerHands.get(PLAYER1_ID)).containsExactly(instant);
            assertThat(resolving.getEffectsToResolve()).containsExactly(declineEffect);
            verify(gameLogService).append(eq(gd), any(GameLogEntry.class));
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("A hand offer whose uncast card is logged already declines after its target without logging it")
        void reportedUncastCardAfterTheTargetDeclinesTheOfferWithoutALogLine() {
            Card instant = createInstant("Returned Mill");
            instant.setOwnerId(PLAYER1_ID);
            CardEffect declineEffect = new DrawCardEffect(1);
            PendingMayAbility offer = new PendingMayAbility(instant, PLAYER1_ID,
                    List.of(new MayCastFromHandWithoutPayingManaCostEffect(false, null, declineEffect)),
                    GameText.plain("Cast it?"));
            StackEntry resolving = resolvingEntry();

            svc.declineHandOfferAfterTargets(gd, player1, new PayFreeCastCostIncreaseEffect.HandOfferCast(offer, 0),
                    new PermanentChoiceContext.HandCastSpellTarget(instant, PLAYER1_ID, List.of(),
                            StackEntryType.INSTANT_SPELL, 0, false, false, Zone.HAND, null, null, null), true);

            assertThat(gd.playerHands.get(PLAYER1_ID)).containsExactly(instant);
            assertThat(resolving.getEffectsToResolve()).containsExactly(declineEffect);
            verify(gameLogService, never()).append(any(), any(GameLogEntry.class));
            verify(inputCompletionService).processMayAbilitiesThenAutoPass(gd);
        }

        @Test
        @DisplayName("A split card is cast through the cast session as its halves, paying no cost increases for the whole card")
        void splitCardIsCastAsItsHalvesThroughTheSession() {
            Card split = splitCard();
            split.setOwnerId(PLAYER1_ID);
            gd.playerHands.get(PLAYER1_ID).add(split);
            when(castingPermissionService.canCastWithCastCondition(gd, PLAYER1_ID, split)).thenReturn(true);

            svc.handleMayCastFromHandWithoutPaying(gd, player1, true, new PendingMayAbility(split, PLAYER1_ID,
                    List.of(new MayCastFromHandWithoutPayingManaCostEffect(false)), GameText.plain("Cast it?")));

            // Each half is judged alone (CR 709.3a); the session refuses the fused card, which has no fuse.
            verify(castSessionService).castFromHand(eq(gd), eq(player1), eq(PLAYER1_ID), eq(split.getId()),
                    argThat(cast -> "{0}".equals(cast.replacementManaCost())
                            && cast.faces().containsAll(java.util.Set.of(SpellFace.FIRST_HALF, SpellFace.SECOND_HALF))),
                    eq(false));
            verify(spellCastingService, never()).paySpellManaCost(any(), any(), any(), anyInt(), anyList());
        }

        @Test
        @DisplayName("Left to the legacy cast, a cast of a card exiled as it resolves, accepted from a round, withdraws the other offers and makes the next round")
        void castOfferWithdrawsTheRoundAndMakesTheNextOne() {
            Card creature = createCreature("Round Bear");
            leaveToTheLegacyCast(creature);
            creature.setOwnerId(PLAYER1_ID);
            gd.playerHands.get(PLAYER1_ID).add(creature);
            when(castingPermissionService.canCastWithCastCondition(gd, PLAYER1_ID, creature)).thenReturn(true);
            CardEffect nextRound = new DrawCardEffect(1);
            MayCastFromHandWithoutPayingManaCostEffect offer = roundOffer(nextRound, true);
            PendingMayAbility sibling = siblingOffer(offer);
            StackEntry resolving = resolvingEntry();

            svc.handleMayCastFromHandWithoutPaying(gd, player1, true,
                    new PendingMayAbility(creature, PLAYER1_ID, List.of(offer), GameText.plain("Cast it?")));

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.pendingMayAbilities).doesNotContain(sibling);
            assertThat(resolving.getEffectsToResolve()).containsExactly(nextRound);
        }

        @Test
        @DisplayName("A cast accepted from a round is proposed with its next round, kept until the session casts it")
        void sessionCastOfferProposesTheRound() {
            Card creature = createCreature("Round Bear");
            creature.setOwnerId(PLAYER1_ID);
            gd.playerHands.get(PLAYER1_ID).add(creature);
            when(castingPermissionService.canCastWithCastCondition(gd, PLAYER1_ID, creature)).thenReturn(true);
            MayCastFromHandWithoutPayingManaCostEffect offer = roundOffer(new DrawCardEffect(1), false);
            PendingMayAbility sibling = siblingOffer(offer);
            StackEntry resolving = resolvingEntry();

            svc.handleMayCastFromHandWithoutPaying(gd, player1, true,
                    new PendingMayAbility(creature, PLAYER1_ID, List.of(offer), GameText.plain("Cast it?")));

            verify(castSessionService).castFromHand(eq(gd), eq(player1), eq(PLAYER1_ID), eq(creature.getId()),
                    argThat(cast -> cast.followUp().ifNotCastEffect() == null), eq(false));
            assertThat(gd.proposedCastOfferRounds).containsKey(creature.getId());
            assertThat(gd.pendingMayAbilities).containsExactly(sibling);
            assertThat(resolving.getEffectsToResolve()).isEmpty();
        }

        @Test
        @DisplayName("A card the offer exiles instead of putting into a graveyard is cast through the cast session so")
        void exiledInsteadGoesToTheCastSession() {
            Card creature = createCreature("Exiled Bear");
            creature.setOwnerId(PLAYER1_ID);
            gd.playerHands.get(PLAYER1_ID).add(creature);
            when(castingPermissionService.canCastWithCastCondition(gd, PLAYER1_ID, creature)).thenReturn(true);
            MayCastFromHandWithoutPayingManaCostEffect offer = roundOffer(new DrawCardEffect(1), true);
            siblingOffer(offer);
            resolvingEntry();

            svc.handleMayCastFromHandWithoutPaying(gd, player1, true,
                    new PendingMayAbility(creature, PLAYER1_ID, List.of(offer), GameText.plain("Cast it?")));

            verify(castSessionService).castFromHand(eq(gd), eq(player1), eq(PLAYER1_ID), eq(creature.getId()),
                    argThat(cast -> cast.exiledInsteadOfGraveyard()), eq(false));
            assertThat(gd.playerHands.get(PLAYER1_ID)).contains(creature);
        }

        @Test
        @DisplayName("A cast from a round that fails after it is accepted keeps the round's other offers and makes no next round")
        void failedCastKeepsTheRound() {
            // The offer lets the split card be cast as no half, so its cast fails once accepted.
            Card split = splitCard();
            split.setOwnerId(PLAYER1_ID);
            gd.playerHands.get(PLAYER1_ID).add(split);
            when(castingPermissionService.canCastWithCastCondition(gd, PLAYER1_ID, split)).thenReturn(true);
            MayCastFromHandWithoutPayingManaCostEffect offer = roundOffer(new DrawCardEffect(1), true)
                    .withCastableSplitModes(List.of());
            PendingMayAbility sibling = siblingOffer(offer);
            StackEntry resolving = resolvingEntry();

            svc.handleMayCastFromHandWithoutPaying(gd, player1, true,
                    new PendingMayAbility(split, PLAYER1_ID, List.of(offer), GameText.plain("Cast it?")));

            assertThat(gd.stack).isEmpty();
            assertThat(gd.pendingMayAbilities).containsExactly(sibling);
            assertThat(resolving.getEffectsToResolve()).isEmpty();
        }

        @Test
        @DisplayName("Left to the legacy cast, a cast of a card exiled as it resolves, accepted from an offer made alone, withdraws the others once cast")
        void loneOfferCastWithdrawsTheOtherOffers() {
            Card creature = createCreature("Lone Bear");
            leaveToTheLegacyCast(creature);
            creature.setOwnerId(PLAYER1_ID);
            gd.playerHands.get(PLAYER1_ID).add(creature);
            when(castingPermissionService.canCastWithCastCondition(gd, PLAYER1_ID, creature)).thenReturn(true);
            MayCastFromHandWithoutPayingManaCostEffect offer =
                    new MayCastFromHandWithoutPayingManaCostEffect(false, true);
            PendingMayAbility other = siblingOffer(offer);

            svc.handleMayCastFromHandWithoutPaying(gd, player1, true,
                    new PendingMayAbility(creature, PLAYER1_ID, List.of(offer), GameText.plain("Cast it?")));

            assertThat(gd.stack).hasSize(1);
            assertThat(gd.pendingMayAbilities).doesNotContain(other);
            assertThat(gd.proposedCastOfferRounds).isEmpty();
        }

        @Test
        @DisplayName("A cast from an offer made alone that fails after it is accepted keeps the other offers")
        void failedLoneOfferCastKeepsTheOtherOffers() {
            // The offer lets the split card be cast as no half, so its cast fails once accepted.
            Card split = splitCard();
            split.setOwnerId(PLAYER1_ID);
            gd.playerHands.get(PLAYER1_ID).add(split);
            when(castingPermissionService.canCastWithCastCondition(gd, PLAYER1_ID, split)).thenReturn(true);
            MayCastFromHandWithoutPayingManaCostEffect offer = new MayCastFromHandWithoutPayingManaCostEffect(false,
                    null, null, true, null).withCastableSplitModes(List.of());
            PendingMayAbility other = siblingOffer(offer);

            svc.handleMayCastFromHandWithoutPaying(gd, player1, true,
                    new PendingMayAbility(split, PLAYER1_ID, List.of(offer), GameText.plain("Cast it?")));

            assertThat(gd.stack).isEmpty();
            assertThat(gd.pendingMayAbilities).containsExactly(other);
            assertThat(gd.proposedCastOfferRounds).isEmpty();
        }

        /** An offer of an "up to N" round, followed once its spell is cast by {@code nextRound}. */
        private MayCastFromHandWithoutPayingManaCostEffect roundOffer(CardEffect nextRound) {
            return roundOffer(nextRound, false);
        }

        /** As {@link #roundOffer(CardEffect)}, its spell exiled as it resolves when {@code exiled}. */
        private MayCastFromHandWithoutPayingManaCostEffect roundOffer(CardEffect nextRound, boolean exiled) {
            return new MayCastFromHandWithoutPayingManaCostEffect(false, UUID.randomUUID(), null, exiled, null)
                    .thenOffering(nextRound);
        }

        /** Another card's offer from the same round as {@code offer}, still pending. */
        private PendingMayAbility siblingOffer(MayCastFromHandWithoutPayingManaCostEffect offer) {
            PendingMayAbility sibling = new PendingMayAbility(createSorcery("Tome Scour"), PLAYER1_ID,
                    List.of(offer), GameText.plain("May cast Tome Scour"));
            gd.pendingMayAbilities.add(sibling);
            return sibling;
        }

        /** The ability making the offers, resolving with nothing left after them. */
        private StackEntry resolvingEntry() {
            StackEntry resolving = new StackEntry(StackEntryType.SORCERY_SPELL, createSorcery("Invoke Calamity"),
                    PLAYER1_ID, "Invoke Calamity", new ArrayList<>());
            gd.pendingEffectResolutionEntry = resolving;
            gd.pendingEffectResolutionIndex = 0;
            return resolving;
        }

        private Card splitCard() {
            Card card = new Card();
            card.setName("Wax // Wane");
            card.setType(CardType.INSTANT);
            card.setSplitHalves(List.of(splitHalf("Wax", "{G}"), splitHalf("Wane", "{W}")));
            card.addSpellEffect(new ChooseOneEffect(List.of(
                    new ChooseOneEffect.ChooseOneOption(
                            "Wax", List.of(new DrawCardEffect(1))).withManaCost("{G}"),
                    new ChooseOneEffect.ChooseOneOption(
                            "Wane", List.of(new DrawCardEffect(1))).withManaCost("{W}"))));
            return card;
        }

        private static OracleData splitHalf(String name, String manaCost) {
            return new OracleData(name, CardType.INSTANT, Set.of(), manaCost, null, List.of(), List.of(),
                    Set.of(), List.of(), "", null, null, Set.of(), null, null, null);
        }
    }
}
