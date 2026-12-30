package com.github.laxika.magicalvibes.service.ability;

import com.github.laxika.magicalvibes.model.ManaPayment;
import com.github.laxika.magicalvibes.service.cast.ActiveStaticEffectStubs;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.ManaSourceTrait;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordToChosenCreatureUntilEndOfTurnEffect;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.LinkedScope;
import com.github.laxika.magicalvibes.model.LinkedChoice;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.rules.TapEvent;
import com.github.laxika.magicalvibes.model.rules.RulesEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import com.github.laxika.magicalvibes.testutil.TestStackDoor;
import com.github.laxika.magicalvibes.model.GameLogEntry;

import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.ManaPool;
import com.github.laxika.magicalvibes.model.PendingMayAbility;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.AwardManaOfColorsAmongControlledEffect;
import com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaEffect;
import com.github.laxika.magicalvibes.model.effect.ManaRestriction;
import com.github.laxika.magicalvibes.model.effect.CantBlockSourceEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CostEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleManaPoolEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfCost;
import com.github.laxika.magicalvibes.model.effect.ExileSourceEquipmentCost;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GraveyardExileScope;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.CountersOnGrantingPermanent;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyNonlandPermanentsWithManaValueEqualToChargeCountersEffect;
import com.github.laxika.magicalvibes.model.effect.MillControllerCost;
import com.github.laxika.magicalvibes.model.effect.MustBlockSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RegenerateEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.PutSelfOnBottomOfOwnersLibraryCost;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.SpellEvents;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.effect.ManaSourceColorSupport;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.model.DepartureSnapshot;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityEffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.effect.normalfx.PlayerInteractionSupport;
import com.github.laxika.magicalvibes.service.event.GameMutationCoordinator;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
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
import java.util.Map;
import java.util.function.Consumer;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ActivatedAbilityExecutionServiceTest {
    @Mock private com.github.laxika.magicalvibes.service.effect.EffectHandlerRegistry effectHandlerRegistry;

    @Test
    void specialActionRunsItsEffectWithoutUsingTheStack() {
        Permanent source = addReadyPermanent(player1Id, createCard("Special action", CardType.ENCHANTMENT));
        var effect = new com.github.laxika.magicalvibes.model.effect.LicidEndEffect();
        var action = new ActivatedAbility(false, "{1}", List.of(effect), "End effect");
        when(effectHandlerRegistry.getHandler(effect)).thenReturn((data, entry, resolved) -> source.tap());

        gameData.priorityPassedBy.add(player2Id);
        service.performSpecialAction(gameData, player1, source, action);
        assertThat(gameData.priorityPassedBy).isEmpty();

        assertThat(source.isTapped()).isTrue();
        assertThat(gameData.stack).isEmpty();
        verify(stateBasedActionService).performStateBasedActions(gameData);
        org.mockito.Mockito.verifyNoInteractions(spellEvents);
    }

    @Mock private com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport damageSupport;
    @Mock private DurationClock durationClock;
    @Mock private com.github.laxika.magicalvibes.service.effect.replacement.mana.LandManaReplacementService landManaReplacementService;
    @Mock private DrawService drawService;
    @Mock private com.github.laxika.magicalvibes.service.graveyard.GraveyardService graveyardService;
    @Mock private PermanentRemovalService permanentRemovalService;
    @Mock private DepartureService departureService;
    @Mock private ManaSourceColorSupport manaSourceColorSupport;
    @Mock private SpellEvents spellEvents;
    @Mock private com.github.laxika.magicalvibes.service.TriggeredAbilityQueueService triggeredAbilityQueueService;
    @Mock private TargetTriggers targetTriggers;
    @Mock private StateBasedActionService stateBasedActionService;
    @Mock private GameQueryService gameQueryService;
    @Mock private PredicateEvaluationService predicateEvaluationService;
    @Mock private PermanentCounterSupport permanentCounterSupport;
    @Mock private com.github.laxika.magicalvibes.service.effect.AmountEvaluationService amountEvaluationService;
    @Mock private com.github.laxika.magicalvibes.service.effect.ConditionEvaluationService conditionEvaluationService;
    @Mock private GameLogService gameLogService;
    @Mock private PlayerInputService playerInputService;
    @Mock private com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry interactionHandlerRegistry;
    @Mock private ManaAbilityEffectHandlerRegistry manaAbilityEffectHandlerRegistry;
    @Mock private LifeSupport lifeSupport;
    @Mock private PlayerInteractionSupport playerInteractionSupport;
    @Mock private GameMutationCoordinator mutationCoordinator;
    @Mock private com.github.laxika.magicalvibes.service.effect.normalfx.ChoosePlayerEffectHandler choosePlayerEffectHandler;

    @InjectMocks
    private ActivatedAbilityExecutionService service;

    private GameData gameData;
    private Player player1;
    private Player player2;
    private UUID player1Id;
    private UUID player2Id;
    /** Runs for each permanent the mocked departure removes, standing in for the triggers its event fires. */
    private Consumer<Permanent> onDeparture;

    @Test
    void restrictedManaBatchRequestsOneColorForTheEntireAmount() {
        Permanent permanent = addReadyPermanent(player1Id, createCard("Mana creature", CardType.CREATURE));
        var effect = new com.github.laxika.magicalvibes.model.effect.AwardRestrictedManaOfColorsEffect(
                List.of(ManaColor.RED, ManaColor.GREEN), new Fixed(2),
                new ManaRestriction.TurnPermanentsFaceUp(), true);
        List<CardEffect> effects = List.of(effect);
        ActivatedAbility ability = new ActivatedAbility(true, null, effects, "Add two mana of one color.");
        stubIsCreature(permanent, true);

        completeAfterCosts(gameData, player1, permanent, ability, effects,
                0, null, null, false);

        verify(interactionHandlerRegistry).begin(eq(gameData), argThat(interaction ->
                interaction instanceof com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice choice
                        && choice.context() instanceof com.github.laxika.magicalvibes.model.ChoiceContext.ManaColorChoice context
                        && !context.oneAtATime() && context.amount() == 2));
        assertThat(gameData.stack).isEmpty();
    }

    @BeforeEach
    void setUp() {
        ActiveStaticEffectStubs.stub(gameQueryService, conditionEvaluationService);
        player1Id = UUID.randomUUID();
        player2Id = UUID.randomUUID();
        player1 = new Player(player1Id, "Player1");
        player2 = new Player(player2Id, "Player2");

        gameData = new GameData(UUID.randomUUID(), "test", player1Id, "Player1");
        gameData.playerIds.add(player1Id);
        gameData.playerIds.add(player2Id);
        gameData.orderedPlayerIds.add(player1Id);
        gameData.orderedPlayerIds.add(player2Id);
        gameData.playerBattlefields.put(player1Id, new ArrayList<>());
        gameData.playerBattlefields.put(player2Id, new ArrayList<>());
        gameData.playerManaPools.put(player1Id, new ManaPool());
        gameData.playerManaPools.put(player2Id, new ManaPool());
        gameData.playerHands.put(player1Id, new ArrayList<>());
        gameData.playerHands.put(player2Id, new ArrayList<>());
        gameData.playerGraveyards.put(player1Id, new ArrayList<>());
        gameData.playerGraveyards.put(player2Id, new ArrayList<>());
        gameData.playerLifeTotals.put(player1Id, 20);
        gameData.playerLifeTotals.put(player2Id, 20);
        gameData.playerIdToName.put(player1Id, "Player1");
        gameData.playerIdToName.put(player2Id, "Player2");
        gameData.activePlayerId = player1Id;

        // Mana amounts resolve through AmountEvaluationService; default flat amounts to their
        // fixed value so the many "Add {W}"-style mana-ability tests don't each need a stub.
        // Dynamic amounts (e.g. SourcePower) are stubbed explicitly per test.
        lenient().when(amountEvaluationService.evaluate(any(), any(), any()))
                .thenAnswer(inv -> inv.getArgument(1) instanceof Fixed f ? f.value() : 0);

        // No Mana Reflection in these tests — every mana production is 1x.
        lenient().when(gameQueryService.manaProductionMultiplier(eq(gameData), any(UUID.class), any(Permanent.class)))
                .thenReturn(1);
        // DamageSupport is a lazy field-injected collaborator, which @InjectMocks skips.
        org.springframework.test.util.ReflectionTestUtils.setField(service, "damageSupport", damageSupport);
        // Stack entries are built by the real factory, over the mocked queries.
        org.springframework.test.util.ReflectionTestUtils.setField(service, "abilityStackEntryFactory",
                new AbilityStackEntryFactory(gameQueryService, null));
        // The mana an ability adds goes through the real support, over the mocked queries.
        org.springframework.test.util.ReflectionTestUtils.setField(service, "manaAbilityManaSupport",
                new com.github.laxika.magicalvibes.service.effect.manafx.ManaAbilityManaSupport(
                        gameQueryService, predicateEvaluationService, manaSourceColorSupport, gameLogService));

        // Cost sacrifices go through the real sacrifice handlers and their payment support, over the mocks.
        com.github.laxika.magicalvibes.service.cost.PermanentSacrificePaymentSupport sacrificeSupport =
                new com.github.laxika.magicalvibes.service.cost.PermanentSacrificePaymentSupport(gameQueryService,
                        predicateEvaluationService, departureService, permanentRemovalService, gameLogService);
        com.github.laxika.magicalvibes.service.cost.CostHandlerRegistry costHandlers =
                com.github.laxika.magicalvibes.testutil.TestCostHandlers.registry(graveyardService, null, gameLogService,
                        predicateEvaluationService, gameQueryService, sacrificeSupport,
                        new com.github.laxika.magicalvibes.service.cost.PermanentMovePaymentSupport(gameQueryService,
                                predicateEvaluationService, permanentRemovalService, departureService, gameLogService), lifeSupport);
        org.springframework.test.util.ReflectionTestUtils.setField(service, "costHandlerRegistry", costHandlers);
        // The completion pays the activation's costs through the real activation costs and their handlers.
        org.springframework.test.util.ReflectionTestUtils.setField(service, "activationCosts",
                new ActivationCosts(costHandlers, lifeSupport, departureService, playerInputService,
                        interactionHandlerRegistry, mutationCoordinator, gameQueryService, sacrificeSupport,
                        org.mockito.Mockito.mock(com.github.laxika.magicalvibes.service.cost.CounterPaymentSupport.class)));
        lenient().when(permanentRemovalService.snapshotEffectivePermanentCard(any(), any()))
                .thenAnswer(inv -> inv.<Permanent>getArgument(1).getCard());
        // The cost handlers find a cost's permanents on the battlefield, under the control of the player whose
        // battlefield holds them.
        lenient().when(gameQueryService.findPermanentById(eq(gameData), any(UUID.class))).thenAnswer(inv ->
                gameData.playerBattlefields.values().stream().flatMap(List::stream)
                        .filter(permanent -> permanent.getId().equals(inv.getArgument(1)))
                        .findFirst().orElse(null));
        lenient().when(gameQueryService.findPermanentController(eq(gameData), any(UUID.class))).thenAnswer(inv ->
                gameData.playerBattlefields.entrySet().stream()
                        .filter(entry -> entry.getValue().stream()
                                .anyMatch(permanent -> permanent.getId().equals(inv.getArgument(1))))
                        .map(java.util.Map.Entry::getKey).findFirst().orElse(null));
        lenient().when(gameQueryService.canSacrificePermanentForCosts(eq(gameData), any())).thenReturn(true);

        // Sacrifices are one departure event: the mock removes each departing permanent from its
        // battlefield and reports it to the caller's hooks, as DepartureService does.
        onDeparture = permanent -> { };
        lenient().when(departureService.departNow(any(), any(), any())).thenAnswer(inv -> {
            DepartureBatch batch = inv.getArgument(1);
            DepartureService.Hooks hooks = inv.getArgument(2);
            hooks.beforePerform().run();
            for (DepartureIntent intent : batch.intents()) {
                for (var entry : gameData.playerBattlefields.entrySet()) {
                    Permanent departing = entry.getValue().stream()
                            .filter(p -> p.getId().equals(intent.permanentId())).findFirst().orElse(null);
                    if (departing != null) {
                        entry.getValue().remove(departing);
                        onDeparture.accept(departing);
                        hooks.afterEach().departed(intent, departing,
                                new DepartureSnapshot(departing, entry.getKey(), false, Map.of(), List.of()),
                                intent.destination().zone());
                    }
                }
            }
            return new DepartureService.Outcome.Done(List.of(), Set.of());
        });
    }

    // =========================================================================
    // Mana ability — immediate resolution (no stack)
    // =========================================================================

    @Nested
    @DisplayName("mana ability — immediate resolution")
    class ManaAbilityImmediateResolution {

        @Test
        @DisplayName("Pain land: adds mana and deals damage without using the stack")
        void painLandAddsManaAndDealsDamage() {
            Card card = createCard("Test Pain Land", CardType.LAND);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new AwardManaEffect(ManaColor.WHITE, 1), DealDamageEffect.to(Subjects.you(), 1));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Add {W}. Deals 1 damage.");

            stubIsCreature(perm, false);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            ManaPool pool = gameData.playerManaPools.get(player1Id);
            assertThat(pool.get(ManaColor.WHITE)).isEqualTo(1);
            verifyPainDamageDealtToController(perm, 1);
            assertThat(gameData.stack).isEmpty();
            verify(stateBasedActionService).performStateBasedActions(gameData);
            verify(mutationCoordinator).invalidateAllPlayerViews(gameData);
        }

        @Test
        @DisplayName("Pain land: colorless ability adds mana without damage")
        void painLandColorlessNoDamage() {
            Card card = createCard("Test Pain Land", CardType.LAND);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new AwardManaEffect(ManaColor.COLORLESS, 1));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Add {C}.");

            stubIsCreature(perm, false);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            ManaPool pool = gameData.playerManaPools.get(player1Id);
            assertThat(pool.get(ManaColor.COLORLESS)).isEqualTo(1);
            assertThat(gameData.playerLifeTotals.get(player1Id)).isEqualTo(20);
            assertThat(gameData.stack).isEmpty();
        }

        @Test
        @DisplayName("A mana-producing ability with a draw effect uses the stack")
        void manaAbilityWithDrawEffectUsesStack() {
            Card card = createCard("Test Mana Artifact", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new AwardManaEffect(ManaColor.COLORLESS, 1), new DrawCardEffect());
            ActivatedAbility ability = new ActivatedAbility(false, null, effects,
                    "Sacrifice this artifact: Add {C}. Draw a card.");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.playerManaPools.get(player1Id).get(ManaColor.COLORLESS)).isZero();
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
            verify(drawService, never()).resolveDrawCard(gameData, player1Id);
        }

        @Test
        @DisplayName("An ability put on the stack announces the players it chooses with its targets")
        void stackedAbilityAnnouncesPlayersChosenWithTargets() {
            Card card = createCard("Test Bauble", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(
                    new com.github.laxika.magicalvibes.model.effect.ChoosePlayerEffect(
                            com.github.laxika.magicalvibes.model.effect.Subjects.eachPlayer(), "a player")
                            .chosenWithTargets(),
                    new DrawCardEffect());
            ActivatedAbility ability = new ActivatedAbility(false, null, effects, "Choose a player. Draw a card.");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack).hasSize(1);
            verify(choosePlayerEffectHandler).announceChosenWithTargets(gameData, gameData.stack.getFirst());
        }

        @Test
        @DisplayName("A library-moving mana cost uses the stack")
        void libraryMovingManaCostUsesStack() {
            Card card = createCard("Test Milling Mana Creature", CardType.CREATURE);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(
                    new MillControllerCost(1),
                    new AwardManaEffect(ManaColor.COLORLESS, 1));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects,
                    "{T}, Mill a card: Add {C}.");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.playerManaPools.get(player1Id).get(ManaColor.COLORLESS)).isZero();
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
        }

        @Test
        @DisplayName("Each-opponent \"when you do\" rider waits as a reflexive trigger instead of dealing damage")
        void eachOpponentRiderQueuesReflexiveTrigger() {
            Card card = createCard("Test Rider Creature", CardType.CREATURE);
            Permanent perm = addReadyPermanent(player1Id, card);
            DealDamageEffect rider = DealDamageEffect.to(Subjects.eachOpponent(), 1);
            var reflexive = new com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect(rider);
            List<CardEffect> effects = List.of(new AwardManaEffect(ManaColor.RED, 1), reflexive);
            ActivatedAbility ability = new ActivatedAbility(true, null, effects,
                    "{T}: Add {R}. When you do, this creature deals 1 damage to each opponent.");
            stubIsCreature(perm, true);
            var triggeredAbilityStackService = org.mockito.Mockito.mock(
                    com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService.class);
            var riderHandler = new com.github.laxika.magicalvibes.service.effect.manafx.ReflexiveManaAbilityRiderEffectHandler(
                    triggeredAbilityStackService);
            when(manaAbilityEffectHandlerRegistry.getHandler(any()))
                    .thenAnswer(inv -> inv.getArgument(0) == reflexive ? riderHandler : null);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.playerManaPools.get(player1Id).get(ManaColor.RED)).isEqualTo(1);
            assertThat(gameData.stack).isEmpty();
            var made = org.mockito.ArgumentCaptor.forClass(StackEntry.class);
            verify(triggeredAbilityStackService).putMade(eq(gameData), made.capture());
            assertThat(made.getValue().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
            assertThat(made.getValue().getControllerId()).isEqualTo(player1Id);
            assertThat(made.getValue().getSourcePermanentId()).isEqualTo(perm.getId());
            assertThat(made.getValue().getEffectsToResolve()).containsExactly(rider);
            verify(damageSupport, never()).dealDamageToPlayer(any(), any(), any(), anyInt());
        }

        @Test
        @DisplayName("Pain land: blue ability adds blue mana and deals damage without stack")
        void painLandBlueAbility() {
            Card card = createCard("Test Pain Land", CardType.LAND);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new AwardManaEffect(ManaColor.BLUE, 1), DealDamageEffect.to(Subjects.you(), 1));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Add {U}. Deals 1 damage.");

            stubIsCreature(perm, false);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            ManaPool pool = gameData.playerManaPools.get(player1Id);
            assertThat(pool.get(ManaColor.BLUE)).isEqualTo(1);
            verifyPainDamageDealtToController(perm, 1);
            assertThat(gameData.stack).isEmpty();
        }

        @Test
        @DisplayName("A mana-producing draw rider uses the stack")
        void drawRiderUsesStack() {
            Card card = createCard("Test Mana Artifact", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(
                    new AwardManaEffect(ManaColor.BLUE),
                    new DrawCardEffect());
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Add {U}. Draw a card.");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
            verify(drawService, never()).resolveDrawCard(gameData, player1Id);
        }

        @Test
        @DisplayName("Activated ability pays X life after activation")
        void payXLifeCostPaysTheAnnouncedX() {
            Card card = createCard("Krumar Initiate", CardType.CREATURE);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(PayLifeCost.x());
            ActivatedAbility ability = new ActivatedAbility(false, "{X}{B}", effects,
                    "{X}{B}: Pay X life.").withXValue();

            completeAfterCosts(gameData, player1, perm, ability, effects,
                    3, null, null, false);

            verify(lifeSupport).applyLifePayment(eq(gameData), eq(player1Id), eq(3), named("Krumar Initiate"));
            assertThat(gameData.stack).hasSize(1);
        }

        @Test
        @DisplayName("Activated ability pays one life for each card in hand")
        void payLifeForEachCardInHandCostPaysCurrentHandSize() {
            Card card = createCard("Hand Cost Equipment", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            gameData.playerHands.get(player1Id).addAll(List.of(new Card(), new Card(), new Card()));
            List<CardEffect> effects = List.of(new PayLifeCost(new CardsInHand(CountScope.CONTROLLER)));
            ActivatedAbility ability = new ActivatedAbility(false, null, effects,
                    "Equip—Pay one life for each card in hand.");

            completeAfterCosts(gameData, player1, perm, ability, effects,
                    0, null, null, false);

            verify(lifeSupport).applyLifePayment(eq(gameData), eq(player1Id), eq(3), named("Hand Cost Equipment"));
            assertThat(gameData.stack).hasSize(1);
        }

        @Test
        @DisplayName("Doubling Cube: doubles all mana in pool immediately")
        void doublingCubeDoublesAllMana() {
            Card card = createCard("Doubling Cube", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new DoubleManaPoolEffect());
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{3}, {T}: Double mana.");

            // Pre-populate pool (costs already paid by caller)
            gameData.playerManaPools.get(player1Id).add(ManaColor.COLORLESS, 2);
            gameData.playerManaPools.get(player1Id).add(ManaColor.RED, 2);

            stubIsCreature(perm, false);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            ManaPool pool = gameData.playerManaPools.get(player1Id);
            assertThat(pool.get(ManaColor.COLORLESS)).isEqualTo(4);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(4);
            assertThat(gameData.stack).isEmpty();
        }

        @Test
        @DisplayName("Myr Reservoir: adds Myr-only colorless mana immediately")
        void myrReservoirAddsMyrOnlyMana() {
            Card card = createCard("Myr Reservoir", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new AwardRestrictedManaEffect(ManaColor.COLORLESS, 2, new ManaRestriction.SubtypeSpellsOrAbilities(CardSubtype.MYR)));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Add {C}{C} (Myr only).");

            stubIsCreature(perm, false);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            ManaPool pool = gameData.playerManaPools.get(player1Id);
            assertThat(pool.getRestrictedMana(new ManaRestriction.SubtypeSpellsOrAbilities(CardSubtype.MYR)::equals, ManaColor.COLORLESS)).isEqualTo(2);
            assertThat(gameData.stack).isEmpty();
        }

        @Test
        void creatureWithGrantedLandTypeFiresLandManaTriggers() {
            Permanent permanent = addReadyPermanent(player1Id, createCard("Creature Land", CardType.CREATURE));
            List<CardEffect> effects = List.of(new AwardManaEffect(ManaColor.GREEN, 1));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Add {G}.");
            stubIsCreature(permanent, true);
            when(gameQueryService.isLand(gameData, permanent)).thenReturn(true);

            completeAfterCosts(gameData, player1, permanent, ability, effects, 0, null, null, false);

            assertThat(rulesEvents(gameData)).anyMatch(event -> event instanceof TapEvent.LandTappedForMana land
                    && land.tappingPlayerId().equals(player1Id) && land.landId().equals(permanent.getId()));
        }

        @Test
        @DisplayName("Mana ability taps the permanent when tap cost is required")
        void manaAbilityTapsPermanent() {
            Card card = createCard("Test Mana Land", CardType.LAND);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new AwardManaEffect(ManaColor.COLORLESS, 1));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Add {C}.");

            stubIsCreature(perm, false);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(perm.isTapped()).isTrue();
            assertThat(rulesEvents(gameData)).contains(new TapEvent.BecameTapped(perm, player1Id, false));
        }

        @Test
        @DisplayName("Mana ability logs the activation")
        void manaAbilityLogs() {
            Card card = createCard("Test Mana Land", CardType.LAND);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new AwardManaEffect(ManaColor.COLORLESS, 1));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Add {C}.");

            stubIsCreature(perm, false);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            verify(gameLogService, atLeastOnce()).append(eq(gameData),
                    argThat((GameLogEntry logEntry) -> logEntry.plainText().contains("activates") && logEntry.plainText().contains("Test Mana Land")));
        }

        @Test
        @DisplayName("GainLifeEffect in mana ability delegates to lifeSupport")
        void gainLifeEffectDelegatesToLifeSupport() {
            Card card = createCard("Test Mana Land", CardType.LAND);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new AwardManaEffect(ManaColor.WHITE, 1), new GainLifeEffect(1));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Add {W}, gain 1 life.");

            stubIsCreature(perm, false);
            when(amountEvaluationService.evaluate(eq(gameData), eq(new Fixed(1)), any())).thenReturn(1);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            verify(lifeSupport).applyGainLife(eq(gameData), eq(player1Id), eq(1), named(perm.getCard().getName()),
                    eq(perm.getCard()), eq(StackEntryType.ACTIVATED_ABILITY), eq(player1Id));
        }

        @Test
        @DisplayName("Each-opponent GainLifeEffect rider gives the life to the opponent")
        void opponentGainLifeEffectDelegatesToOpponent() {
            Card card = createCard("Test Mana Land", CardType.LAND);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(
                    new AwardManaEffect(ManaColor.RED, 1),
                    new GainLifeEffect(new Fixed(1), Subjects.eachOpponent()));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects,
                    "{T}: Add {R}. An opponent gains 1 life.");

            stubIsCreature(perm, false);
            when(amountEvaluationService.evaluate(eq(gameData), eq(new Fixed(1)), any())).thenReturn(1);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            verify(lifeSupport).applyGainLife(eq(gameData), eq(player2Id), eq(1), named(card.getName()), eq(card),
                    eq(StackEntryType.ACTIVATED_ABILITY), eq(player1Id));
            verify(lifeSupport, never()).applyGainLife(eq(gameData), eq(player1Id), eq(1), named(card.getName()),
                    eq(card), eq(StackEntryType.ACTIVATED_ABILITY), eq(player1Id));
        }

        @Test
        @DisplayName("ConditionalEffect GainLife rider applies only when condition is met")
        void conditionalGainLifeRiderAppliesWhenConditionMet() {
            Card card = createCard("Avid Reclaimer", CardType.CREATURE);
            Permanent perm = addReadyPermanent(player1Id, card);
            var condition = new com.github.laxika.magicalvibes.model.condition.ControlsPermanent(
                    new com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate(CardSubtype.NISSA));
            List<CardEffect> effects = List.of(
                    new AwardManaEffect(ManaColor.GREEN, 1),
                    new com.github.laxika.magicalvibes.model.effect.ConditionalEffect(condition, new GainLifeEffect(2)));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects,
                    "{T}: Add {G}. If you control a Nissa planeswalker, you gain 2 life.");

            stubIsCreature(perm, true);
            when(amountEvaluationService.evaluate(eq(gameData), eq(new Fixed(1)), any())).thenReturn(1);
            when(amountEvaluationService.evaluate(eq(gameData), eq(new Fixed(2)), any())).thenReturn(2);
            when(conditionEvaluationService.isMet(eq(gameData), eq(condition), any())).thenReturn(true);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            verify(lifeSupport).applyGainLife(eq(gameData), eq(player1Id), eq(2), named(perm.getCard().getName()),
                    eq(perm.getCard()), eq(StackEntryType.ACTIVATED_ABILITY), eq(player1Id));
            assertThat(gameData.playerManaPools.get(player1Id).get(ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("ConditionalEffect GainLife rider is skipped when condition is not met")
        void conditionalGainLifeRiderSkippedWhenConditionNotMet() {
            Card card = createCard("Avid Reclaimer", CardType.CREATURE);
            Permanent perm = addReadyPermanent(player1Id, card);
            var condition = new com.github.laxika.magicalvibes.model.condition.ControlsPermanent(
                    new com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate(CardSubtype.NISSA));
            List<CardEffect> effects = List.of(
                    new AwardManaEffect(ManaColor.GREEN, 1),
                    new com.github.laxika.magicalvibes.model.effect.ConditionalEffect(condition, new GainLifeEffect(2)));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects,
                    "{T}: Add {G}. If you control a Nissa planeswalker, you gain 2 life.");

            stubIsCreature(perm, true);
            when(amountEvaluationService.evaluate(eq(gameData), eq(new Fixed(1)), any())).thenReturn(1);
            when(conditionEvaluationService.isMet(eq(gameData), eq(condition), any())).thenReturn(false);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            verify(lifeSupport, never()).applyGainLife(any(), any(), org.mockito.ArgumentMatchers.anyInt());
            assertThat(gameData.playerManaPools.get(player1Id).get(ManaColor.GREEN)).isEqualTo(1);
        }

        @Test
        @DisplayName("Source-power mana ability adds mana equal to effective power")
        void awardManaEqualToSourcePowerAddsCorrectAmount() {
            Card card = createCreature("Marwyn, the Nurturer");
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new AwardManaEffect(ManaColor.GREEN, new SourcePower()));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects,
                    "{T}: Add an amount of {G} equal to Marwyn's power.");

            stubIsCreature(perm, true);
            when(amountEvaluationService.evaluate(eq(gameData), eq(new SourcePower()), any())).thenReturn(4);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            ManaPool pool = gameData.playerManaPools.get(player1Id);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(4);
            assertThat(pool.getSourceMana(ManaSourceTrait.CREATURE, ManaColor.GREEN)).isEqualTo(4);
            assertThat(gameData.stack).isEmpty();
        }

        @Test
        @DisplayName("Source-power mana ability produces no mana when power is 0 or less")
        void awardManaEqualToSourcePowerNoManaWhenZeroPower() {
            Card card = createCreature("Marwyn, the Nurturer");
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new AwardManaEffect(ManaColor.GREEN, new SourcePower()));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects,
                    "{T}: Add an amount of {G} equal to Marwyn's power.");

            stubIsCreature(perm, true);
            when(amountEvaluationService.evaluate(eq(gameData), eq(new SourcePower()), any())).thenReturn(0);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            ManaPool pool = gameData.playerManaPools.get(player1Id);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(0);
            assertThat(gameData.stack).isEmpty();
        }

        @Test
        @DisplayName("AwardAnyColorManaEffect begins a color-choice interaction")
        void awardAnyColorManaSendsChoiceMessage() {
            Card card = createCard("Test Any-Color Land", CardType.LAND);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(
                    new com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect());
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Add one mana of any color.");

            stubIsCreature(perm, false);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            verify(interactionHandlerRegistry).begin(eq(gameData),
                    any(com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice.class));
        }

        @Test
        @DisplayName("Source-color any-color mana carries the source into the color choice")
        void sourceColorAnyColorManaCarriesSourceIntoChoice() {
            Card card = createCreature("Test Source-Color Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(
                    new com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect(true));
            ActivatedAbility ability = new ActivatedAbility(false, null, effects,
                    "Add one mana and become that color.");

            stubIsCreature(perm, true);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            verify(interactionHandlerRegistry).begin(eq(gameData), argThat(interaction ->
                    interaction instanceof com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice colorChoice
                            && colorChoice.context() instanceof com.github.laxika.magicalvibes.model.ChoiceContext.ManaColorChoice choice
                            && perm.getId().equals(choice.sourcePermanentId())));
        }

        @Test
        @DisplayName("SkipNextUntapEffect(SELF) rider on a mana ability increments skipUntapCount inline")
        void skipNextUntapSelfRiderOnManaAbility() {
            Card card = createCreature("Oasis Ritualist");
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(
                    new com.github.laxika.magicalvibes.model.effect.SkipNextUntapEffect(
                            com.github.laxika.magicalvibes.model.effect.Subjects.source()),
                    new com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect(2));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects,
                    "{T}, Exert this creature: Add two mana of any one color.");

            stubIsCreature(perm, true);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(WaitingEffects.nextUntapStepsSkipped(gameData, perm.getId())).isEqualTo(1);
            assertThat(gameData.stack).isEmpty();
            verify(interactionHandlerRegistry).begin(eq(gameData),
                    any(com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice.class));
        }
    }

    // =========================================================================
    // Self-targeting detection
    // =========================================================================

    @Nested
    @DisplayName("self-targeting detection")
    class SelfTargetingDetection {

        @Test
        @DisplayName("A self boost auto-targets source permanent on the stack")
        void boostSelfAutoTargets() {
            Card card = createCreature("Test Boost Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(BoostEffect.self(1, 1));
            ActivatedAbility ability = new ActivatedAbility(false, null, effects, "Boost self");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getTargetId()).isEqualTo(perm.getId());
        }

        @Test
        @DisplayName("RegenerateEffect (non-targeting) auto-targets source permanent")
        void regenerateAutoTargets() {
            Card card = createCreature("Test Regenerate Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new RegenerateEffect());
            ActivatedAbility ability = new ActivatedAbility(false, "{1}{G}", effects, "Regenerate");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getTargetId()).isEqualTo(perm.getId());
        }

        @Test
        @DisplayName("AnimatePermanentsEffect (self scope) auto-targets source permanent")
        void animateSelfAutoTargets() {
            Card card = createCard("Test Artifact", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new AnimatePermanentsEffect(2, 2, List.of(), Set.of()));
            ActivatedAbility ability = new ActivatedAbility(false, "{W}", effects, "Animate");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getTargetId()).isEqualTo(perm.getId());
        }

        @Test
        @DisplayName("AnimatePermanentsEffect (manland) auto-targets source permanent")
        void animateLandAutoTargets() {
            Card card = createCard("Test Land", CardType.LAND);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new AnimatePermanentsEffect(3, 3, List.of(), Set.of(), CardColor.GREEN));
            ActivatedAbility ability = new ActivatedAbility(false, "{1}{G}", effects, "Animate land");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getTargetId()).isEqualTo(perm.getId());
        }

        @Test
        @DisplayName("PutCountersEffect.onSelf auto-targets source permanent")
        void putChargeCounterAutoTargets() {
            Card card = createCard("Test Artifact", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(PutCountersEffect.onSelf(CounterType.CHARGE));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Put a charge counter.");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getTargetId()).isEqualTo(perm.getId());
        }
    }

    // =========================================================================
    // Stack push — non-mana abilities
    // =========================================================================

    @Nested
    @DisplayName("stack push — non-mana abilities")
    class StackPush {

        @Test
        @DisplayName("Non-mana ability is pushed onto the stack")
        void nonManaAbilityPushedToStack() {
            Card card = createCreature("Test Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(BoostEffect.self(1, 1));
            ActivatedAbility ability = new ActivatedAbility(false, null, effects, "Boost self");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
            verify(targetTriggers).checkBecomesTargetOfAbilityTriggers(gameData);
            verify(stateBasedActionService).performStateBasedActions(gameData);
            verify(mutationCoordinator).invalidateAllPlayerViews(gameData);
        }

        @Test
        @DisplayName("Stack entry has correct controller")
        void stackEntryHasCorrectController() {
            Card card = createCreature("Test Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(BoostEffect.self(1, 1));
            ActivatedAbility ability = new ActivatedAbility(false, null, effects, "Boost self");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack.getFirst().getControllerId()).isEqualTo(player1Id);
        }

        @Test
        @DisplayName("Stack entry preserves the active player")
        void stackEntryHasCorrectActivePlayer() {
            gameData.activePlayerId = player2Id;
            Card card = createCreature("Test Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(BoostEffect.self(1, 1));
            ActivatedAbility ability = new ActivatedAbility(false, null, effects, "Boost self");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack.getFirst().getActivePlayerId()).isEqualTo(player2Id);
        }

        @Test
        @DisplayName("Stack entry has correct source permanent ID")
        void stackEntryHasCorrectSourcePermanent() {
            Card card = createCreature("Test Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(BoostEffect.self(1, 1));
            ActivatedAbility ability = new ActivatedAbility(false, null, effects, "Boost self");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack.getFirst().getSourcePermanentId()).isEqualTo(perm.getId());
        }

        @Test
        @DisplayName("Stack entry description includes card name")
        void stackEntryDescriptionIncludesCardName() {
            Card card = createCreature("Blight Mamba");
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new RegenerateEffect());
            ActivatedAbility ability = new ActivatedAbility(false, "{1}{G}", effects, "Regenerate");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack.getFirst().getDescription()).contains("Blight Mamba");
            assertThat(gameData.stack.getFirst().getDescription()).contains("ability");
        }

        @Test
        @DisplayName("Tap ability taps the permanent when pushed to stack")
        void tapAbilityTapsPermanent() {
            Card card = createCard("Test Artifact", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(PutCountersEffect.onSelf(CounterType.CHARGE));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Put a charge counter.");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(perm.isTapped()).isTrue();
            assertThat(rulesEvents(gameData)).contains(new TapEvent.BecameTapped(perm, player1Id, false));
        }

        @Test
        @DisplayName("Non-tap ability does not tap the permanent")
        void nonTapAbilityDoesNotTap() {
            Card card = createCreature("Test Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new RegenerateEffect());
            ActivatedAbility ability = new ActivatedAbility(false, "{1}{G}", effects, "Regenerate");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(perm.isTapped()).isFalse();
            assertThat(rulesEvents(gameData)).noneMatch(TapEvent.BecameTapped.class::isInstance);
        }

        @Test
        @DisplayName("Activation logs the action")
        void activationLogs() {
            Card card = createCreature("Blight Mamba");
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new RegenerateEffect());
            ActivatedAbility ability = new ActivatedAbility(false, "{1}{G}", effects, "Regenerate");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            verify(gameLogService, atLeastOnce()).append(eq(gameData),
                    argThat((GameLogEntry logEntry) -> logEntry.plainText().contains("activates") && logEntry.plainText().contains("Blight Mamba")));
        }

        @Test
        @DisplayName("Pending may abilities are processed after non-mana ability activation")
        void pendingMayAbilitiesProcessed() {
            Card card = createCreature("Test Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(BoostEffect.self(1, 1));
            ActivatedAbility ability = new ActivatedAbility(false, null, effects, "Boost self");

            // Set up a pending may ability so the code path is hit
            gameData.pendingMayAbilities.add(new PendingMayAbility(
                    card, player1Id, List.of(new DrawCardEffect(1)), GameText.plain("Draw a card")));

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            verify(playerInputService).processNextMayAbility(gameData);
        }
    }

    // =========================================================================
    // Effect snapshotting — cost filtering and baked-in values
    // =========================================================================

    @Nested
    @DisplayName("effect snapshotting")
    class EffectSnapshotting {

        @Test
        @DisplayName("SacrificeSelfCost is filtered out of stack entry effects")
        void sacrificeSelfCostFilteredFromStack() {
            Card card = createCard("Test Replica", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            Permanent target = addReadyPermanent(player2Id, createCreature("Target Creature"));
            List<CardEffect> effects = List.of(new SacrificeSelfCost(), ReturnToHandEffect.target());
            ActivatedAbility ability = new ActivatedAbility(false, "{1}{U}", effects, "Bounce target");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, target.getId(), null, false);

            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getEffectsToResolve())
                    .noneMatch(e -> e instanceof SacrificeSelfCost);
            assertThat(gameData.stack.getFirst().getEffectsToResolve())
                    .anyMatch(e -> e instanceof ReturnToHandEffect);
        }

        @Test
        @DisplayName("CantBlockSourceEffect gets source permanent ID baked in")
        void cantBlockSourceGetsIdBakedIn() {
            Card card = createCreature("Test Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            Permanent target = addReadyPermanent(player2Id, createCreature("Target Creature"));
            List<CardEffect> effects = List.of(new CantBlockSourceEffect(null));
            ActivatedAbility ability = new ActivatedAbility(false, "{1}{R}", effects, "Can't block");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, target.getId(), null, false);

            assertThat(gameData.stack).hasSize(1);
            CantBlockSourceEffect snapshot = gameData.stack.getFirst().getEffectsToResolve().stream()
                    .filter(e -> e instanceof CantBlockSourceEffect)
                    .map(e -> (CantBlockSourceEffect) e)
                    .findFirst().orElseThrow();
            assertThat(snapshot.sourcePermanentId()).isEqualTo(perm.getId());
        }

        @Test
        @DisplayName("MustBlockSourceEffect gets source permanent ID baked in")
        void mustBlockSourceGetsIdBakedIn() {
            Card card = createCreature("Test Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            Permanent target = addReadyPermanent(player2Id, createCreature("Target Creature"));
            List<CardEffect> effects = List.of(new MustBlockSourceEffect(null));
            ActivatedAbility ability = new ActivatedAbility(false, "{1}{R}", effects, "Must block");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, target.getId(), null, false);

            assertThat(gameData.stack).hasSize(1);
            MustBlockSourceEffect snapshot = gameData.stack.getFirst().getEffectsToResolve().stream()
                    .filter(e -> e instanceof MustBlockSourceEffect)
                    .map(e -> (MustBlockSourceEffect) e)
                    .findFirst().orElseThrow();
            assertThat(snapshot.sourcePermanentId()).isEqualTo(perm.getId());
        }

        @Test
        @DisplayName("A must-block naming another target keeps that target instead of the source")
        void mustBlockOfAnotherTargetIsNotBoundToSource() {
            Permanent perm = addReadyPermanent(player1Id, createCreature("Test Creature"));
            Permanent target = addReadyPermanent(player2Id, createCreature("Target Creature"));
            MustBlockSourceEffect mustBlock = MustBlockSourceEffect.targetBlocksTarget(0, 1);
            List<CardEffect> effects = List.of(mustBlock);
            ActivatedAbility ability = new ActivatedAbility(false, "{1}{R}", effects, "Must block");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, target.getId(), null, false);

            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getEffectsToResolve()).containsExactly(mustBlock);
        }

        @Test
        @DisplayName("A gained \"the chosen creature\" ability binds the choice made under its gain, not the source's own")
        void gainedChosenCreatureAbilityBindsTheChoiceUnderItsGain() {
            Permanent perm = addReadyPermanent(player1Id, createCreature("Borrower"));
            Permanent ownChoice = addReadyPermanent(player1Id, createCreature("Own Choice"));
            Permanent gainedChoice = addReadyPermanent(player1Id, createCreature("Gained Choice"));
            String gainLink = LinkedScope.gainLink(UUID.randomUUID());
            perm.setLinkedChoice(LinkedChoice.CHOSEN_PERMANENT, ownChoice.getId());
            perm.setLinkedChoice(LinkedChoice.CHOSEN_PERMANENT, gainedChoice.getId(), gainLink);
            List<CardEffect> effects = List.of(
                    new GrantKeywordToChosenCreatureUntilEndOfTurnEffect(Keyword.INDESTRUCTIBLE, null));
            ActivatedAbility ability = new ActivatedAbility(false, null, effects, "The chosen creature gains indestructible")
                    .withGainLink(gainLink);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            StackEntry entry = gameData.stack.getFirst();
            assertThat(entry.getGainLink()).isEqualTo(gainLink);
            assertThat(entry.getEffectsToResolve()).containsExactly(
                    new GrantKeywordToChosenCreatureUntilEndOfTurnEffect(Keyword.INDESTRUCTIBLE, gainedChoice.getId()));
        }

        @Test
        @DisplayName("DealDamageEffect damage bound to the granting permanent's counters")
        void grantSourceCounterDamageBindsGrantingPermanent() {
            Card card = createCreature("Test Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            Permanent aura = addReadyPermanent(player1Id, createCard("Test Aura", CardType.ENCHANTMENT));
            Permanent target = addReadyPermanent(player2Id, createCreature("Target Creature"));
            List<CardEffect> effects = List.of(DealDamageEffect.toTargetCreature(new CountersOnGrantingPermanent(CounterType.ARROW)));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Deal X")
                    .withGrantSource(aura.getId());

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, target.getId(), null, false);

            assertThat(gameData.stack).hasSize(1);
            DealDamageEffect snapshot = gameData.stack.getFirst().getEffectsToResolve().stream()
                    .filter(e -> e instanceof DealDamageEffect)
                    .map(e -> (DealDamageEffect) e)
                    .findFirst().orElseThrow();
            assertThat(snapshot.damage()).isEqualTo(new CountersOnGrantingPermanent(CounterType.ARROW, aura.getId()));
        }

        @Test
        @DisplayName("DealDamageEffect damage bound to the granting permanent's counters")
        void grantSourceAnyCounterDamageBindsGrantingPermanent() {
            Card card = createCreature("Test Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            Permanent aura = addReadyPermanent(player1Id, createCard("Test Aura", CardType.ENCHANTMENT));
            Permanent target = addReadyPermanent(player2Id, createCreature("Target Creature"));
            List<CardEffect> effects = List.of(DealDamageEffect.toAnyTarget(new CountersOnGrantingPermanent(CounterType.ARROW)));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Deal X")
                    .withGrantSource(aura.getId());

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, target.getId(), null, false);

            assertThat(gameData.stack).hasSize(1);
            DealDamageEffect snapshot = gameData.stack.getFirst().getEffectsToResolve().stream()
                    .filter(e -> e instanceof DealDamageEffect)
                    .map(e -> (DealDamageEffect) e)
                    .findFirst().orElseThrow();
            assertThat(snapshot.damage()).isEqualTo(new CountersOnGrantingPermanent(CounterType.ARROW, aura.getId()));
        }

        @Test
        @DisplayName("Binding the granting permanent's counters keeps the any-target damage's other components")
        void grantSourceAnyCounterDamageKeepsItsOtherComponents() {
            Card card = createCreature("Test Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            Permanent aura = addReadyPermanent(player1Id, createCard("Test Aura", CardType.ENCHANTMENT));
            Permanent target = addReadyPermanent(player2Id, createCreature("Target Creature"));
            DealDamageEffect granted = DealDamageEffect.toAnyTarget(new CountersOnGrantingPermanent(CounterType.ARROW)).recordingDamageDealt();
            List<CardEffect> effects = List.of(granted);
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Deal X")
                    .withGrantSource(aura.getId());

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, target.getId(), null, false);

            DealDamageEffect snapshot = gameData.stack.getFirst().getEffectsToResolve().stream()
                    .filter(e -> e instanceof DealDamageEffect)
                    .map(e -> (DealDamageEffect) e)
                    .findFirst().orElseThrow();
            assertThat(snapshot).isEqualTo(granted.withDamage(
                    new CountersOnGrantingPermanent(CounterType.ARROW, aura.getId())));
        }
    }

    // =========================================================================
    // Self-sacrifice flow (SacrificeSelfCost)
    // =========================================================================

    @Nested
    @DisplayName("self-sacrifice flow")
    class SelfSacrificeFlow {

        @Test
        @DisplayName("SacrificeSelfCost removes permanent via removal service")
        void sacrificeRemovesPermanent() {
            Card card = createCard("Test Replica", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            Permanent target = addReadyPermanent(player2Id, createCreature("Target Creature"));
            List<CardEffect> effects = List.of(new SacrificeSelfCost(), ReturnToHandEffect.target());
            ActivatedAbility ability = new ActivatedAbility(false, "{1}{U}", effects, "Bounce target");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, target.getId(), null, false);

            verifySacrificed(perm);
        }

        @Test
        @DisplayName("Aura's self-sacrifice RegenerateEffect targets the enchanted creature")
        void auraSacrificeRegenerateTargetsEnchantedCreature() {
            Permanent creature = addReadyPermanent(player2Id, createCreature("Enchanted Creature"));
            Card aura = createCard("Test Aura", CardType.ENCHANTMENT);
            aura.setSubtypes(List.of(CardSubtype.AURA));
            Permanent auraPerm = addReadyPermanent(player1Id, aura);
            auraPerm.setAttachedTo(creature.getId());

            List<CardEffect> effects = List.of(new SacrificeSelfCost(), new RegenerateEffect());
            ActivatedAbility ability = new ActivatedAbility(false, null, effects,
                    "Sacrifice this Aura: Regenerate enchanted creature.");

            completeAfterCosts(gameData, player1, auraPerm, ability, effects, 0, null, null, false);

            // Enchanted creature must be captured before the sacrifice cost removes the Aura's link.
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getTargetId()).isEqualTo(creature.getId());
        }

        @Test
        @DisplayName("SacrificeSelfCost passes the correct permanent to removal service")
        void sacrificePassesCorrectPermanent() {
            Card card = createCard("Neurok Replica", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            Permanent target = addReadyPermanent(player2Id, createCreature("Target Creature"));
            List<CardEffect> effects = List.of(new SacrificeSelfCost(), ReturnToHandEffect.target());
            ActivatedAbility ability = new ActivatedAbility(false, "{1}{U}", effects, "Bounce target");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, target.getId(), null, false);

            verifySacrificed(perm);
        }

        @Test
        @DisplayName("SacrificeSelfCost still pushes ability on stack")
        void sacrificeStillPushesAbilityOnStack() {
            Card card = createCard("Test Replica", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            Permanent target = addReadyPermanent(player2Id, createCreature("Target Creature"));
            List<CardEffect> effects = List.of(new SacrificeSelfCost(), ReturnToHandEffect.target());
            ActivatedAbility ability = new ActivatedAbility(false, "{1}{U}", effects, "Bounce target");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, target.getId(), null, false);

            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
        }

        @Test
        @DisplayName("SacrificeSelfCost(trackPower) snapshots effective power into xValue")
        void trackPowerSnapshotsIntoXValue() {
            Card card = createCreature("Mausoleum Wanderer");
            Permanent perm = addReadyPermanent(player1Id, card);
            Permanent target = addReadyPermanent(player2Id, createCreature("Target Creature"));
            when(gameQueryService.getEffectivePower(gameData, perm)).thenReturn(3);

            List<CardEffect> effects = List.of(new SacrificeSelfCost(true), ReturnToHandEffect.target());
            ActivatedAbility ability = new ActivatedAbility(false, null, effects, "Sac for X");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, target.getId(), null, false);

            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getXValue()).isEqualTo(3);
        }
    }

    // =========================================================================
    // Exile self cost
    // =========================================================================

    @Nested
    @DisplayName("exile self cost")
    class ExileSelfCostFlow {

        @Test
        @DisplayName("ExileSelfCost exiles permanent via removal service")
        void exileSelfCostExilesPermanent() {
            Card card = createCard("Test Exile Artifact", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new ExileSelfCost(), new DrawCardEffect(1));
            ActivatedAbility ability = new ActivatedAbility(false, null, effects, "Exile self: draw a card");

            when(gameQueryService.findPermanentById(gameData, perm.getId())).thenReturn(perm);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            verify(departureService).departNow(eq(gameData),
                    eq(DepartureBatch.moving(List.of(perm), Destination.exile())), any());
        }

        @Test
        @DisplayName("ExileSelfCost still pushes ability on stack")
        void exileSelfCostStillPushesAbilityOnStack() {
            Card card = createCard("Test Exile Artifact", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new ExileSelfCost(), new DrawCardEffect(1));
            ActivatedAbility ability = new ActivatedAbility(false, null, effects, "Exile self: draw a card");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
            // ExileSelfCost should be filtered from the snapshot effects
            assertThat(gameData.stack.getFirst().getEffectsToResolve())
                    .noneMatch(e -> e instanceof ExileSelfCost);
            assertThat(gameData.stack.getFirst().getEffectsToResolve())
                    .anyMatch(e -> e instanceof DrawCardEffect);
        }
    }

    @Nested
    @DisplayName("exile source equipment cost")
    class ExileSourceEquipmentCostFlow {

        @Test
        @DisplayName("ExileSourceEquipmentCost exiles the granting Equipment")
        void exileSourceEquipmentCostExilesGrantingEquipment() {
            Permanent creature = addReadyPermanent(player1Id, createCreature("Equipped Creature"));
            Permanent equipment = addReadyPermanent(player1Id, createCard("Test Equipment", CardType.ARTIFACT));
            List<CardEffect> effects = List.of(new ExileSourceEquipmentCost(), new DrawCardEffect(1));
            ActivatedAbility ability = new ActivatedAbility(false, null, effects,
                    "Exile the granting Equipment: draw a card").withGrantSource(equipment.getId());
            when(gameQueryService.findPermanentById(eq(gameData), any(UUID.class))).thenAnswer(inv ->
                    gameData.playerBattlefields.values().stream().flatMap(List::stream)
                            .filter(p -> p.getId().equals(inv.getArgument(1))).findFirst().orElse(null));

            completeAfterCosts(gameData, player1, creature, ability, effects,
                    0, null, null, false);

            verify(departureService).departNow(eq(gameData),
                    eq(DepartureBatch.moving(List.of(equipment), Destination.exile())), any());
            assertThat(gameData.stack.getFirst().getEffectsToResolve())
                    .noneMatch(e -> e instanceof ExileSourceEquipmentCost);
        }
    }

    @Nested
    @DisplayName("put self on bottom of library cost")
    class PutSelfOnBottomOfOwnersLibraryCostFlow {

        @Test
        @DisplayName("moves the source permanent to the bottom of its owner's library")
        void putsSourceOnLibraryBottom() {
            Card card = createCard("Test Navigator", CardType.CREATURE);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new PutSelfOnBottomOfOwnersLibraryCost(), new DrawCardEffect(1));
            ActivatedAbility ability = new ActivatedAbility(false, null, effects, "Put self on bottom: draw a card");

            when(gameQueryService.findPermanentById(gameData, perm.getId())).thenReturn(perm);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            verify(departureService).departNow(eq(gameData),
                    eq(DepartureBatch.moving(List.of(perm), Destination.libraryBottom())), any());
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getEffectsToResolve())
                    .noneMatch(e -> e instanceof PutSelfOnBottomOfOwnersLibraryCost);
        }
    }

    // =========================================================================
    // Death trigger ordering after sacrifice-as-cost (CR 603.3)
    // =========================================================================

    @Nested
    @DisplayName("death trigger ordering after sacrifice-as-cost (CR 603.3)")
    class SacrificeDeathTriggerOrdering {

        @Test
        @DisplayName("Death trigger from sacrifice is on top of activated ability on the stack")
        void deathTriggerOnTopOfActivatedAbility() {
            Card card = createCard("Test Spellbomb", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new SacrificeSelfCost(),
                new ExileCardsEffect(GraveyardExileScope.TARGET_PLAYER_ENTIRE));
            ActivatedAbility ability = new ActivatedAbility(false, null, effects, "Exile graveyard");

            // Simulate death trigger being added during sacrifice
            onDeparture = departed -> {
                StackEntry trigger = TestStackDoor.triggered(card, player1Id,
                        "Death trigger", List.of(new DrawCardEffect(1)));
                gameData.stack.add(trigger);
            };

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, player2Id, null, false);

            assertThat(gameData.stack).hasSize(2);
            assertThat(gameData.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
            assertThat(gameData.stack.getLast().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
        }

        @Test
        @DisplayName("Activated ability is bottom of stack with correct effect")
        void activatedAbilityIsBottomWithCorrectEffect() {
            Card card = createCard("Test Spellbomb", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new SacrificeSelfCost(),
                new ExileCardsEffect(GraveyardExileScope.TARGET_PLAYER_ENTIRE));
            ActivatedAbility ability = new ActivatedAbility(false, null, effects, "Exile graveyard");

            onDeparture = departed -> {
                StackEntry trigger = TestStackDoor.triggered(card, player1Id,
                        "Death trigger", List.of(new DrawCardEffect(1)));
                gameData.stack.add(trigger);
            };

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, player2Id, null, false);

            assertThat(gameData.stack.getFirst().getEffectsToResolve())
                    .anyMatch(e -> e instanceof ExileCardsEffect ge
                        && ge.scope() == GraveyardExileScope.TARGET_PLAYER_ENTIRE);
        }

        @Test
        @DisplayName("Death trigger is top of stack with DrawCardEffect")
        void deathTriggerIsTopWithDrawCardEffect() {
            Card card = createCard("Test Spellbomb", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new SacrificeSelfCost(),
                new ExileCardsEffect(GraveyardExileScope.TARGET_PLAYER_ENTIRE));
            ActivatedAbility ability = new ActivatedAbility(false, null, effects, "Exile graveyard");

            onDeparture = departed -> {
                StackEntry trigger = TestStackDoor.triggered(card, player1Id,
                        "Death trigger", List.of(new DrawCardEffect(1)));
                gameData.stack.add(trigger);
            };

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, player2Id, null, false);

            assertThat(gameData.stack.getLast().getEffectsToResolve())
                    .anyMatch(e -> e instanceof DrawCardEffect);
        }

        @Test
        @DisplayName("Mana ability with sacrifice: death trigger goes on stack, mana resolves immediately")
        void manaAbilityDeathTriggerOnStack() {
            Card card = createCard("Test Chromatic Star", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new SacrificeSelfCost(), new AwardManaEffect(ManaColor.WHITE, 1));
            ActivatedAbility ability = new ActivatedAbility(false, "{1}", effects, "{1}, Sacrifice: Add one mana.");

            stubIsCreature(perm, false);

            onDeparture = departed -> {
                StackEntry trigger = TestStackDoor.triggered(card, player1Id,
                        "Death trigger", List.of(new DrawCardEffect(1)));
                gameData.stack.add(trigger);
            };

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            // CR 603.3: Mana ability resolves immediately (no stack entry for mana).
            // Death trigger is deferred to pendingManaAbilityTriggers, NOT placed on the stack.
            assertThat(gameData.stack).isEmpty();
            assertThat(gameData.pendingManaAbilityTriggers).hasSize(1);
            assertThat(gameData.pendingManaAbilityTriggers.getFirst().getEntryType()).isEqualTo(StackEntryType.TRIGGERED_ABILITY);
            assertThat(gameData.pendingManaAbilityTriggers.getFirst().getEffectsToResolve())
                    .anyMatch(e -> e instanceof DrawCardEffect);
        }

        @Test
        @DisplayName("Sacrifice without death trigger: only activated ability on stack")
        void sacrificeWithoutDeathTriggerOnlyAbilityOnStack() {
            Card card = createCard("Test Replica", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            Permanent target = addReadyPermanent(player2Id, createCreature("Target Creature"));
            List<CardEffect> effects = List.of(new SacrificeSelfCost(), ReturnToHandEffect.target());
            ActivatedAbility ability = new ActivatedAbility(false, "{1}{U}", effects, "Bounce target");

            // No death trigger added during sacrifice (mock does nothing by default)

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, target.getId(), null, false);

            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
        }
    }

    // =========================================================================
    // Charge counter snapshotting before sacrifice
    // =========================================================================

    @Nested
    @DisplayName("charge counter snapshotting")
    class ChargeCounterSnapshotting {

        @Test
        @DisplayName("DrawCardEffect(CountersOnSource) entry carries the source snapshot for post-sacrifice resolution")
        void drawCardEntryCarriesSourcePermanentSnapshot() {
            Card card = createCard("Culling Dais", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.CHARGE, 3);
            List<CardEffect> effects = List.of(new SacrificeSelfCost(),
                    new DrawCardEffect(new CountersOnSource(CounterType.CHARGE)));
            ActivatedAbility ability = new ActivatedAbility(false, "{1}", effects, "{1}, Sacrifice: Draw cards.");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack).hasSize(1);
            Permanent snapshot = gameData.stack.getFirst().getSourcePermanentSnapshot();
            assertThat(snapshot).isNotSameAs(perm);
            assertThat(snapshot.getCounterCount(CounterType.CHARGE)).isEqualTo(3);
            verifySacrificed(perm);
        }

        @Test
        @DisplayName("GainLifeEffect(CountersOnSource) entry carries the source snapshot for post-sacrifice resolution")
        void gainLifeEntryCarriesSourcePermanentSnapshot() {
            Card card = createCard("Golden Urn", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.CHARGE, 5);
            List<CardEffect> effects = List.of(new SacrificeSelfCost(),
                    new GainLifeEffect(new CountersOnSource(CounterType.CHARGE)));
            ActivatedAbility ability = new ActivatedAbility(false, null, effects, "Sacrifice: Gain life.");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack).hasSize(1);
            Permanent snapshot = gameData.stack.getFirst().getSourcePermanentSnapshot();
            assertThat(snapshot).isNotSameAs(perm);
            assertThat(snapshot.getCounterCount(CounterType.CHARGE)).isEqualTo(5);
        }

        @Test
        @DisplayName("Charge-counter-scaled effect snapshots counters as xValue")
        void snapshotsChargeCounters() {
            Card card = createCard("Ratchet Bomb", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            perm.setCounterCount(CounterType.CHARGE, 4);
            List<CardEffect> effects = List.of(new DestroyNonlandPermanentsWithManaValueEqualToChargeCountersEffect());
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}, Sacrifice: Destroy.");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getXValue()).isEqualTo(4);
        }

        @Test
        @DisplayName("Charge counters snapshot to 0 when permanent has no counters")
        void snapshotZeroCounters() {
            Card card = createCard("Ratchet Bomb", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            // No charge counters set
            List<CardEffect> effects = List.of(new DestroyNonlandPermanentsWithManaValueEqualToChargeCountersEffect());
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}, Sacrifice: Destroy.");

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getXValue()).isEqualTo(0);
        }
    }

    // =========================================================================
    // Priority preservation / clearing after activation (CR 605.3b)
    // =========================================================================

    @Nested
    @DisplayName("post-activation priority state")
    class PostActivationState {

        @Test
        @DisplayName("CR 605.3b: Mana ability does NOT clear priority")
        void manaAbilityPreservesPriority() {
            Card card = createCard("Test Mana Land", CardType.LAND);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new AwardManaEffect(ManaColor.COLORLESS, 1));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Add {C}.");
            gameData.priorityPassedBy.add(player1Id);

            stubIsCreature(perm, false);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            // Mana abilities don't use the stack and don't affect priority (CR 605.3b)
            assertThat(gameData.priorityPassedBy).containsExactly(player1Id);
        }

        @Test
        @DisplayName("CR 605.3b: Mana ability preserves opponent's priority pass")
        void manaAbilityPreservesOpponentPriorityPass() {
            Card card = createCard("Test Mana Land", CardType.LAND);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new AwardManaEffect(ManaColor.WHITE, 1));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Add {W}.");
            // Simulate: active player passed, non-active is tapping mana before casting
            gameData.activePlayerId = player2Id;
            gameData.priorityPassedBy.add(player2Id);

            stubIsCreature(perm, false);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            // Active player's priority pass should still be recorded
            assertThat(gameData.priorityPassedBy).containsExactly(player2Id);
        }

        @Test
        @DisplayName("CR 605.3b: Pain land mana ability does NOT clear priority")
        void painLandManaAbilityPreservesPriority() {
            Card card = createCard("Test Pain Land", CardType.LAND);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new AwardManaEffect(ManaColor.WHITE, 1), DealDamageEffect.to(Subjects.you(), 1));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Add {W}. Deals 1 damage.");
            gameData.priorityPassedBy.add(player2Id);

            stubIsCreature(perm, false);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.priorityPassedBy).containsExactly(player2Id);
        }

        @Test
        @DisplayName("CR 605.3b: Mana ability with empty priorityPassedBy keeps it empty")
        void manaAbilityWithEmptyPriorityKeepsItEmpty() {
            Card card = createCard("Test Mana Land", CardType.LAND);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new AwardManaEffect(ManaColor.GREEN, 1));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects, "{T}: Add {G}.");

            stubIsCreature(perm, false);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.priorityPassedBy).isEmpty();
        }

        @Test
        @DisplayName("Non-mana ability clears priority (puts ability on stack)")
        void priorityClearedAfterStackPush() {
            Card card = createCreature("Test Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new RegenerateEffect());
            ActivatedAbility ability = new ActivatedAbility(false, "{1}{G}", effects, "Regenerate");
            gameData.priorityPassedBy.add(player1Id);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.priorityPassedBy).isEmpty();
        }

        @Test
        @DisplayName("Non-mana ability clears priority even when both players had passed")
        void nonManaAbilityClearsBothPasses() {
            Card card = createCreature("Test Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new RegenerateEffect());
            ActivatedAbility ability = new ActivatedAbility(false, "{1}{G}", effects, "Regenerate");
            gameData.priorityPassedBy.add(player1Id);
            gameData.priorityPassedBy.add(player2Id);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.priorityPassedBy).isEmpty();
        }
    }

    // =========================================================================
    // Sacrifice creature cost does NOT set nonTargeting flag
    // =========================================================================

    @Nested
    @DisplayName("sacrifice creature cost targeting flag")
    class SacrificeCreatureTargetingFlag {

        @Test
        @DisplayName("Sacrifice creature cost ability does not set nonTargeting on stack entry")
        void sacrificeCreatureCostDoesNotSetNonTargeting() {
            Card card = createCreature("Test Hopper");
            Permanent perm = addReadyPermanent(player1Id, card);
            Permanent target = addReadyPermanent(player2Id, createCreature("Target Creature"));
            List<CardEffect> effects = List.of(ReturnToHandEffect.target());
            ActivatedAbility ability = new ActivatedAbility(false, null, effects,
                    "Sacrifice a creature: Return target creature to its owner's hand.");

            // With the permanent-choice handler flow, completeActivation
            // is called with a PaidActivation that targets
            completeAfterCosts(gameData, player1, perm, ability, effects, 0, target.getId(), null, false);

            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().isNonTargeting()).isFalse();
        }
    }

    // =========================================================================
    // CR 603.3: Mana-ability sacrifice defers triggers to pendingManaAbilityTriggers
    // =========================================================================

    @Nested
    @DisplayName("mana-ability trigger deferral (CR 603.3)")
    class ManaAbilityTriggerDeferral {

        @Test
        @DisplayName("Sacrifice-cost triggers deferred to pendingManaAbilityTriggers for mana abilities")
        void sacrificeCostTriggersDeferredForManaAbility() {
            Card card = createCard("Test Artifact", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new SacrificeSelfCost(), new AwardManaEffect(ManaColor.COLORLESS, 2));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects,
                    "{T}, Sacrifice: Add {C}{C}.");

            stubIsCreature(perm, false);

            // Simulate a death trigger being pushed onto the stack by the sacrifice
            onDeparture = departed -> {
                gameData.stack.add(TestStackDoor.triggered(new Card(), player2Id, "Viridian Revel trigger", List.of(new DrawCardEffect())));
            };

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            // Trigger should be deferred, NOT on the stack
            assertThat(gameData.stack).isEmpty();
            assertThat(gameData.pendingManaAbilityTriggers).hasSize(1);
            assertThat(gameData.pendingManaAbilityTriggers.getFirst().getDescription())
                    .isEqualTo("Viridian Revel trigger");
        }

        @Test
        @DisplayName("No pending triggers when mana ability sacrifice produces no triggers")
        void noPendingTriggersWhenNoTriggersFired() {
            Card card = createCard("Test Artifact", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new SacrificeSelfCost(), new AwardManaEffect(ManaColor.COLORLESS, 1));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects,
                    "{T}, Sacrifice: Add {C}.");

            stubIsCreature(perm, false);

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            assertThat(gameData.stack).isEmpty();
            assertThat(gameData.pendingManaAbilityTriggers).isEmpty();
        }

        @Test
        @DisplayName("Priority NOT cleared when mana-ability triggers are deferred")
        void priorityNotClearedOnDeferral() {
            Card card = createCard("Test Artifact", CardType.ARTIFACT);
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(new SacrificeSelfCost(), new AwardManaEffect(ManaColor.COLORLESS, 1));
            ActivatedAbility ability = new ActivatedAbility(true, null, effects,
                    "{T}, Sacrifice: Add {C}.");

            stubIsCreature(perm, false);

            // Pre-set priority state
            gameData.priorityPassedBy.add(player2Id);

            onDeparture = departed -> {
                gameData.stack.add(TestStackDoor.triggered(new Card(), player2Id, "trigger", List.of()));
            };

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, null, null, false);

            // Priority should be preserved (not cleared) — it's deferred
            assertThat(gameData.priorityPassedBy).contains(player2Id);
        }

        @Test
        @DisplayName("Non-mana ability with sacrifice flushes pending mana-ability triggers on top")
        void nonManaAbilityFlushesPendingManaAbilityTriggers() {
            // Pre-populate pending triggers (from a prior mana ability activation)
            StackEntry pendingTrigger = TestStackDoor.triggered(new Card(), player2Id, "Pending Viridian Revel", List.of());
            gameData.pendingManaAbilityTriggers.add(pendingTrigger);

            Card card = createCreature("Test Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            // Non-mana ability: no ManaProducingEffect, has a target
            List<CardEffect> effects = List.of(ReturnToHandEffect.target());
            ActivatedAbility ability = new ActivatedAbility(true, null, effects,
                    "{T}: Return target permanent to hand.");

            Permanent target = addReadyPermanent(player2Id, createCreature("Target"));

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, target.getId(), null, false);

            // Stack: ability (bottom), then flushed pending trigger (top)
            assertThat(gameData.stack).hasSize(2);
            assertThat(gameData.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
            assertThat(gameData.stack.getLast().getDescription()).isEqualTo("Pending Viridian Revel");
            assertThat(gameData.pendingManaAbilityTriggers).isEmpty();
        }

        @Test
        @DisplayName("Non-mana ability with no pending triggers does not change stack")
        void nonManaAbilityNoPendingTriggersNoChange() {
            Card card = createCreature("Test Creature");
            Permanent perm = addReadyPermanent(player1Id, card);
            List<CardEffect> effects = List.of(ReturnToHandEffect.target());
            ActivatedAbility ability = new ActivatedAbility(true, null, effects,
                    "{T}: Return target permanent to hand.");

            Permanent target = addReadyPermanent(player2Id, createCreature("Target"));

            completeAfterCosts(gameData, player1, perm, ability, effects, 0, target.getId(), null, false);

            // Only the ability itself on the stack
            assertThat(gameData.stack).hasSize(1);
            assertThat(gameData.stack.getFirst().getEntryType()).isEqualTo(StackEntryType.ACTIVATED_ABILITY);
            assertThat(gameData.pendingManaAbilityTriggers).isEmpty();
        }
    }

    @Nested
    @DisplayName("mana of colors among permanents you control")
    class ManaOfColorsAmongControlled {

        private final com.github.laxika.magicalvibes.model.filter.PermanentPredicate counted =
                new com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate();

        private Permanent activateWithColors(boolean creatureSource, AwardManaOfColorsAmongControlledEffect effect,
                                             Set<CardColor> colors) {
            Permanent source = addReadyPermanent(player1Id, createCreature("Mana source"));
            Permanent countedPermanent = addReadyPermanent(player1Id, createCard("Counted permanent", CardType.ENCHANTMENT));
            lenient().when(predicateEvaluationService.matchesPermanentPredicate(eq(gameData), any(), any()))
                    .thenAnswer(inv -> inv.getArgument(2) == effect.predicate() && inv.getArgument(1) == countedPermanent);
            lenient().when(gameQueryService.getEffectiveColors(gameData, countedPermanent)).thenReturn(colors);
            stubIsCreature(source, creatureSource);
            List<CardEffect> effects = List.of(effect);
            completeAfterCosts(gameData, player1, source,
                    new ActivatedAbility(true, null, effects, "Add mana."), effects, 0, null, null, false);
            return source;
        }

        @Test
        @DisplayName("One of each adds one mana of every color found, as creature mana from a creature")
        void oneOfEachAddsEveryColor() {
            activateWithColors(true, AwardManaOfColorsAmongControlledEffect.oneOfEachColor(counted),
                    Set.of(CardColor.WHITE, CardColor.GREEN));

            ManaPool pool = gameData.playerManaPools.get(player1Id);
            assertThat(pool.get(ManaColor.WHITE)).isEqualTo(1);
            assertThat(pool.get(ManaColor.GREEN)).isEqualTo(1);
            assertThat(pool.getSourceMana(ManaSourceTrait.CREATURE, ManaColor.WHITE)).isEqualTo(1);
            assertThat(pool.getSourceMana(ManaSourceTrait.CREATURE, ManaColor.GREEN)).isEqualTo(1);
            verify(interactionHandlerRegistry, never()).begin(any(), any());
        }

        @Test
        @DisplayName("One chosen color with a single color found adds it as creature mana from a creature")
        void oneChosenColorWithOneColorMarksCreatureMana() {
            activateWithColors(true, AwardManaOfColorsAmongControlledEffect.oneChosenColor(counted),
                    Set.of(CardColor.RED));

            ManaPool pool = gameData.playerManaPools.get(player1Id);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getSourceMana(ManaSourceTrait.CREATURE, ManaColor.RED)).isEqualTo(1);
            verify(interactionHandlerRegistry, never()).begin(any(), any());
        }

        @Test
        @DisplayName("One chosen color from a noncreature source is not creature mana")
        void oneChosenColorFromNoncreatureIsNotCreatureMana() {
            activateWithColors(false, AwardManaOfColorsAmongControlledEffect.oneChosenColor(counted),
                    Set.of(CardColor.RED));

            ManaPool pool = gameData.playerManaPools.get(player1Id);
            assertThat(pool.get(ManaColor.RED)).isEqualTo(1);
            assertThat(pool.getSourceMana(ManaSourceTrait.CREATURE, ManaColor.RED)).isZero();
        }

        @Test
        @DisplayName("One chosen color with several colors found asks for one of them, keeping the creature source")
        void oneChosenColorWithSeveralColorsAsks() {
            activateWithColors(true, AwardManaOfColorsAmongControlledEffect.oneChosenColor(counted),
                    Set.of(CardColor.BLUE, CardColor.BLACK));

            verify(interactionHandlerRegistry).begin(eq(gameData), argThat(interaction ->
                    interaction instanceof com.github.laxika.magicalvibes.model.PendingInteraction.ColorChoice choice
                            && choice.context() instanceof com.github.laxika.magicalvibes.model.ChoiceContext.ManaColorChoice context
                            && context.provenance().has(ManaSourceTrait.CREATURE) && context.amount() == 1
                            && context.sourcePermanentId() != null
                            && choice.options().equals(List.of("BLACK", "BLUE"))));
            assertThat(gameData.playerManaPools.get(player1Id).getTotalAllMana()).isZero();
        }

        @Test
        @DisplayName("No color among the counted permanents adds no mana")
        void noColorAddsNoMana() {
            activateWithColors(true, AwardManaOfColorsAmongControlledEffect.oneOfEachColor(counted), Set.of());

            assertThat(gameData.playerManaPools.get(player1Id).getTotalAllMana()).isZero();
            verify(interactionHandlerRegistry, never()).begin(any(), any());
        }
    }

    // =========================================================================
    // Helper methods
    // =========================================================================

    private Permanent addReadyPermanent(UUID playerId, Card card) {
        Permanent perm = new Permanent(card);
        perm.setSummoningSick(false);
        gameData.playerBattlefields.get(playerId).add(perm);
        return perm;
    }

    private Card createCard(String name, CardType type) {
        Card card = new Card();
        card.setName(name);
        card.setType(type);
        return card;
    }

    private Card createCreature(String name) {
        Card card = new Card();
        card.setName(name);
        card.setType(CardType.CREATURE);
        card.setManaCost("{G}");
        card.setColor(CardColor.GREEN);
        card.setPower(2);
        card.setToughness(2);
        return card;
    }

    /** Verifies the activation sacrificed {@code perm} through a departure batch. */
    private void verifySacrificed(Permanent perm) {
        verify(departureService).departNow(eq(gameData), argThat(batch -> batch.intents().stream()
                .anyMatch(intent -> intent.equals(DepartureIntent.sacrifice(perm.getId())))), any());
    }

    private void stubIsCreature(Permanent perm, boolean value) {
        when(gameQueryService.isCreature(gameData, perm)).thenReturn(value);
    }

    /** The pain is an ordinary damage event: the unmodified amount goes to DamageSupport. */
    private void verifyPainDamageDealtToController(Permanent perm, int damage) {
        verify(damageSupport).dealDamageToPlayer(eq(gameData), argThat(entry ->
                perm.getId().equals(entry.getSourcePermanentId())), eq(player1Id), eq(damage));
    }

    /** The rules events the game emitted so far, in order. */
    private static List<RulesEvent> rulesEvents(GameData gameData) {
        return gameData.rulesEvents.pending().stream().flatMap(batch -> batch.events().stream()).toList();
    }

    /** A source text every player reads as {@code name}. */
    private static GameText named(String name) {
        return argThat((GameText source) -> source != null && name.equals(source.renderPublic()));
    }

    /**
     * Completes the activation of {@code ability} of {@code permanent} once its mana is paid, paying the costs among
     * {@code abilityEffects} with what the ability names for each itself, with no further targets or damage division.
     */
    private void completeAfterCosts(GameData gameData, Player player, Permanent permanent, ActivatedAbility ability,
                                    List<CardEffect> abilityEffects, int xValue, UUID targetId, Zone targetZone,
                                    boolean nonTargeting) {
        List<CostEffect> costs = abilityEffects.stream()
                .filter(CostEffect.class::isInstance)
                .map(CostEffect.class::cast)
                .toList();
        service.completeActivation(gameData, player, permanent, ability, abilityEffects, new PaidActivation(xValue,
                targetId, targetZone, null, null, nonTargeting, List.of(), costs, null, null,
                ManaPayment.NONE));
    }
}
