package com.github.laxika.magicalvibes.service.input.choice;

import static org.mockito.ArgumentMatchers.argThat;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.DepartureCause;
import com.github.laxika.magicalvibes.model.DepartureIntent;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.testutil.TestDepartures;
import java.util.Optional;
import com.github.laxika.magicalvibes.service.effect.normalfx.PlannedCounterReplacementSupport;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.StaticOrbEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.battlefield.PreEntryChoiceSupport;
import com.github.laxika.magicalvibes.service.cast.ManaSpendRules;
import com.github.laxika.magicalvibes.service.combat.CombatDamageService;
import com.github.laxika.magicalvibes.service.combat.CombatResult;
import com.github.laxika.magicalvibes.service.combat.attack.CombatAttackService;
import com.github.laxika.magicalvibes.service.combat.block.CombatBlockService;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.effect.normalfx.BendOrBreakEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.CulturalExchangeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.EquipoiseSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PutAttackingCreaturesOnTopOrBottomOfLibraryEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.PutMatchingPermanentsOnTopOfOwnersLibrariesEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RagingRiverEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RaidingPartyEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.SeparateIntoPilesEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.SimultaneousCounterSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.TapUntapSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.VoteEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.WhimsOfTheFatesEffectHandler;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.MultiPermanentChoiceHandlerService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceTriggerHandlerService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.spell.CastSessionService;
import com.github.laxika.magicalvibes.service.spell.CastTargetSupport;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.trigger.StackedDividedDamageTriggerService;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TargetTriggers;
import com.github.laxika.magicalvibes.service.trigger.pipeline.TriggeredAbilityStackService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@DisplayName("Multi-permanent choice continuations: combat, proliferate, trigger targets, casts, entries, turn steps, "
        + "resolving effects and piles")
class MultiStepMultiPermanentChoiceContinuationsTest {

    private GameData gameData;
    private Player alice;
    private Player bob;
    private GameQueryService gameQueryService;
    private GameLogService gameLogService;
    private PermanentRemovalService permanentRemovalService;
    private DepartureService departureService;
    private PlayerInputService playerInputService;

    @BeforeEach
    void setUp() {
        alice = new Player(UUID.randomUUID(), "Alice");
        bob = new Player(UUID.randomUUID(), "Bob");
        gameData = new GameData(UUID.randomUUID(), "test-game", alice.getId(), "Alice");
        gameData.playerIds.add(alice.getId());
        gameData.playerIds.add(bob.getId());
        gameData.orderedPlayerIds.add(alice.getId());
        gameData.orderedPlayerIds.add(bob.getId());
        gameData.playerIdToName.put(alice.getId(), "Alice");
        gameData.playerIdToName.put(bob.getId(), "Bob");
        gameQueryService = mock(GameQueryService.class);
        gameLogService = mock(GameLogService.class);
        permanentRemovalService = mock(PermanentRemovalService.class);
        departureService = TestDepartures.moving();
        playerInputService = mock(PlayerInputService.class);
    }

    @SuppressWarnings("unchecked")
    private static <T> ObjectProvider<T> provider(T bean) {
        ObjectProvider<T> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(bean);
        return provider;
    }

    private Permanent permanent(String name, UUID controllerId) {
        Card card = new Card();
        card.setName(name);
        card.setOwnerId(controllerId);
        Permanent permanent = new Permanent(card);
        when(gameQueryService.findPermanentById(gameData, permanent.getId())).thenReturn(permanent);
        when(gameQueryService.findPermanentController(gameData, permanent.getId())).thenReturn(controllerId);
        return permanent;
    }

    private void awaitSomething() {
        gameData.interaction.beginInteraction(new PendingInteraction.ColorChoice(alice.getId(), null, null, null,
                List.of("A"), "Next"));
    }

    @Nested
    @DisplayName("Combat choices")
    class Combat {

        private TurnProgressionService turnProgressionService;
        private CombatBlockService combatBlockService;
        private CombatAttackService combatAttackService;
        private StateBasedActionService stateBasedActionService;
        private PutAttackingCreaturesOnTopOrBottomOfLibraryEffectHandler aetherspoutsHandler;
        private CombatMultiChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            turnProgressionService = mock(TurnProgressionService.class);
            combatBlockService = mock(CombatBlockService.class);
            combatAttackService = mock(CombatAttackService.class);
            stateBasedActionService = mock(StateBasedActionService.class);
            aetherspoutsHandler = mock(PutAttackingCreaturesOnTopOrBottomOfLibraryEffectHandler.class);
            continuation = new CombatMultiChoiceContinuation(gameQueryService, gameLogService,
                    permanentRemovalService, departureService, stateBasedActionService, turnProgressionService, combatBlockService,
                    combatAttackService, aetherspoutsHandler);
        }

        @Test
        @DisplayName("Camouflage's piles block and the combat goes on with the result")
        void camouflagePilesGoOnWithCombat() {
            var context = new MultiPermanentChoiceContext.CamouflagePileChoice(bob.getId(), List.of(), List.of(),
                    List.of(), null);
            when(combatBlockService.completeCamouflagePileChoice(gameData, context, List.of()))
                    .thenReturn(CombatResult.AUTO_PASS_ONLY);

            Epilogue epilogue = continuation.apply(gameData, bob, context, List.of());

            verify(turnProgressionService).handleCombatResult(CombatResult.AUTO_PASS_ONLY, gameData);
            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("An enlistment that asks more goes no further")
        void enlistmentAskingMoreStops() {
            var context = new MultiPermanentChoiceContext.Enlistment(alice.getId(), List.of(), Map.of(), List.of(),
                    List.of(), Set.of(), Map.of(), Map.of());

            Epilogue epilogue = continuation.apply(gameData, alice, context, List.of());

            verify(combatAttackService).completeEnlistmentChoice(gameData, List.of(), context);
            verifyNoInteractions(stateBasedActionService, turnProgressionService);
            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A finished enlistment checks state-based actions, then the combat goes on")
        void finishedEnlistmentGoesOnWithCombat() {
            var context = new MultiPermanentChoiceContext.Enlistment(alice.getId(), List.of(), Map.of(), List.of(),
                    List.of(), Set.of(), Map.of(), Map.of());
            when(combatAttackService.completeEnlistmentChoice(gameData, List.of(), context))
                    .thenReturn(CombatResult.AUTO_PASS_ONLY);
            gameData.status = GameStatus.RUNNING;

            continuation.apply(gameData, alice, context, List.of());

            verify(stateBasedActionService).performStateBasedActions(gameData);
            verify(turnProgressionService).handleCombatResult(CombatResult.AUTO_PASS_ONLY, gameData);
        }

        @Test
        @DisplayName("A return-to-hand attack cost refuses a permanent the attacker no longer controls")
        void returnCostRefusesAPermanentNoLongerControlled() {
            Permanent stolen = permanent("Island", bob.getId());

            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new MultiPermanentChoiceContext.ReturnToHandAttackCost(1), List.of(stolen.getId())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("A selected permanent is no longer controlled by the attacker");
        }

        @Test
        @DisplayName("A return-to-hand attack cost takes exactly as many permanents as it asks")
        void returnCostTakesExactlyTheCount() {
            var choice = new PendingInteraction.MultiPermanentChoice(alice.getId(),
                    List.of(UUID.randomUUID(), UUID.randomUUID()), 2,
                    new MultiPermanentChoiceContext.ReturnToHandAttackCost(2), "Return two");

            assertThatThrownBy(() -> ChoiceContinuationRegistry.requireMultiPermanentShape(choice,
                    List.of(choice.validIds().getFirst())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Must select exactly 2 permanents");
        }

        @Test
        @DisplayName("A paid return-to-hand attack cost returns each permanent and keeps the priority passes")
        void returnCostReturnsEach() {
            Permanent island = permanent("Island", alice.getId());

            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.ReturnToHandAttackCost(1), List.of(island.getId()));

            verify(departureService).departNow(eq(gameData),
                    eq(DepartureBatch.moving(List.of(island), Destination.hand())), any());
            verify(permanentRemovalService).removeOrphanedAuras(gameData);
            assertThat(epilogue).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }

        @Test
        @DisplayName("Aetherspouts asks the next owner with this owner's answer carried on, moving nothing yet")
        void aetherspoutsAsksTheNextOwner() {
            Permanent top = permanent("Bear", alice.getId());
            Permanent bottom = permanent("Elf", alice.getId());
            Permanent later = permanent("Goblin", bob.getId());
            when(aetherspoutsHandler.beginNextChoice(any(), any(), any(), any(), any())).thenReturn(true);

            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.PutAttackingCreaturesOnLibrary(
                            List.of(top.getId(), bottom.getId()), List.of(later.getId()), List.of(), List.of(),
                            "Aetherspouts"),
                    List.of(top.getId()));

            verify(aetherspoutsHandler).beginNextChoice(gameData, "Aetherspouts", List.of(later.getId()),
                    List.of(top.getId()), List.of(bottom.getId()));
            verifyNoInteractions(permanentRemovalService);
            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("Aetherspouts's last answer puts the chosen on top and the rest on the bottom")
        void aetherspoutsLastAnswerMovesThem() {
            Permanent top = permanent("Bear", alice.getId());
            Permanent bottom = permanent("Elf", alice.getId());

            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.PutAttackingCreaturesOnLibrary(
                            List.of(top.getId(), bottom.getId()), List.of(), List.of(), List.of(), "Aetherspouts"),
                    List.of(top.getId()));

            verify(departureService).departNow(eq(gameData), eq(DepartureBatch.of(List.of(
                    new DepartureIntent(top.getId(), DepartureCause.OTHER, Destination.libraryTop()),
                    new DepartureIntent(bottom.getId(), DepartureCause.OTHER, Destination.libraryBottom())))), any());
            verify(permanentRemovalService).removeOrphanedAuras(gameData);
            assertThat(epilogue).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }

        @Test
        @DisplayName("Oracle en-Vec's chosen creatures must attack next turn, keeping the priority passes")
        void attackNextTurnRestrictsAttackers() {
            Card oracle = new Card();
            oracle.setName("Oracle en-Vec");
            int floatingBefore = gameData.floatingEffects.size() + gameData.scheduledFloatingEffects.size();

            Epilogue epilogue = continuation.apply(gameData, bob,
                    new MultiPermanentChoiceContext.ChooseCreaturesToAttackNextTurn(bob.getId(), alice.getId(),
                            oracle), List.of());

            assertThat(gameData.floatingEffects.size() + gameData.scheduledFloatingEffects.size())
                    .isEqualTo(floatingBefore + 2);
            assertThat(epilogue).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }
    }

    @Nested
    @DisplayName("Proliferating")
    class Proliferating {

        private CombatDamageService combatDamageService;
        private TurnProgressionService turnProgressionService;
        private ProliferateContinuation continuation;
        private PermanentCounterSupport permanentCounterSupport;
        private PlannedCounterReplacementSupport plannedCounterReplacementSupport;

        @BeforeEach
        void setUp() {
            combatDamageService = mock(CombatDamageService.class);
            turnProgressionService = mock(TurnProgressionService.class);
            permanentCounterSupport = mock(PermanentCounterSupport.class);
            plannedCounterReplacementSupport = mock(PlannedCounterReplacementSupport.class);
            continuation = new ProliferateContinuation(gameQueryService, gameLogService, permanentCounterSupport,
                    plannedCounterReplacementSupport, mock(LifeSupport.class), playerInputService,
                    turnProgressionService, provider(combatDamageService));
        }

        @Test
        @DisplayName("The last proliferate, choosing nothing, keeps the priority passes after state-based actions")
        void lastProliferateEnds() {
            Epilogue epilogue = continuation.apply(gameData, alice, new MultiPermanentChoiceContext.Proliferate(1),
                    List.of());

            verify(gameLogService).append(eq(gameData), any(GameLogEntry.class));
            assertThat(epilogue).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }

        @Test
        @DisplayName("The proliferating player puts another counter of each kind a chosen permanent has, all at once")
        void chosenPermanentGetsACounterOfEachKind() {
            Permanent golem = permanent("Golem", bob.getId());
            golem.setCounterCount(CounterType.CHARGE, 2);
            golem.setCounterCount(CounterType.OIL, 1);
            List<ChoiceContext.PlannedCounters> planned = List.of(
                    new ChoiceContext.PlannedCounters(golem.getId(), CounterType.CHARGE, 1, alice.getId()),
                    new ChoiceContext.PlannedCounters(golem.getId(), CounterType.OIL, 1, alice.getId()));
            when(plannedCounterReplacementSupport.applyReplacements(eq(gameData), argThat(asked ->
                    new java.util.HashSet<>(asked).equals(new java.util.HashSet<>(planned))), any()))
                    .thenReturn(Optional.of(planned));

            continuation.apply(gameData, alice, new MultiPermanentChoiceContext.Proliferate(1),
                    List.of(golem.getId()));

            verify(permanentCounterSupport).putPlannedCounters(gameData, planned);
        }

        @Test
        @DisplayName("No counter is put while a permanent's controller orders the counter replacements")
        void waitsForReplacementOrder() {
            Permanent golem = permanent("Golem", bob.getId());
            golem.setCounterCount(CounterType.CHARGE, 1);
            when(plannedCounterReplacementSupport.applyReplacements(eq(gameData), any(), any()))
                    .thenReturn(Optional.empty());

            Epilogue epilogue = continuation.apply(gameData, alice, new MultiPermanentChoiceContext.Proliferate(1),
                    List.of(golem.getId()));

            verifyNoInteractions(permanentCounterSupport);
            assertThat(epilogue).isEqualTo(Epilogue.PUBLISH_STATE);
        }

        @Test
        @DisplayName("Proliferating again asks the next proliferate among the permanents with counters")
        void proliferateAgainAsksTheNext() {
            Permanent golem = permanent("Golem", alice.getId());
            golem.setCounterCount(CounterType.CHARGE, 1);
            gameData.playerBattlefields.put(alice.getId(), new ArrayList<>(List.of(golem)));

            Epilogue epilogue = continuation.apply(gameData, alice, new MultiPermanentChoiceContext.Proliferate(2),
                    List.of());

            verify(playerInputService).beginMultiPermanentChoice(eq(gameData), eq(alice.getId()),
                    eq(List.of(golem.getId())), eq(1), eq(new MultiPermanentChoiceContext.Proliferate(1)),
                    any(String.class));
            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A proliferate before combat damage is checked carries on the parked combat damage step")
        void proliferateLinkCarriesOnCombatDamage() {
            when(combatDamageService.isParkedWithDamageDealt(gameData)).thenReturn(true);
            when(combatDamageService.resolveCombatDamage(gameData)).thenReturn(CombatResult.AUTO_PASS_ONLY);

            Epilogue epilogue = continuation.apply(gameData, alice, new MultiPermanentChoiceContext.Proliferate(1),
                    List.of());

            verify(turnProgressionService).handleCombatResult(CombatResult.AUTO_PASS_ONLY, gameData);
            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A proliferate for combat damage that used the stack carries on the damage's resolution")
        void proliferateLinkCarriesOnCombatDamageOnTheStack() {
            gameData.pendingEffectResolutionEntry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, new Card(),
                    alice.getId(), "Combat damage", List.of());
            when(combatDamageService.isParkedWithDamageDealt(gameData)).thenReturn(true);
            when(combatDamageService.resolveCombatDamage(gameData)).thenReturn(CombatResult.DONE);

            Epilogue epilogue = continuation.apply(gameData, alice, new MultiPermanentChoiceContext.Proliferate(1),
                    List.of());

            verify(turnProgressionService, never()).handleCombatResult(any(), any());
            assertThat(epilogue).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }
    }

    @Nested
    @DisplayName("Trigger target groups")
    class TriggerTargets {

        private PermanentChoiceTriggerHandlerService triggerHandler;
        private TriggeredAbilityStackService triggeredAbilityStackService;
        private TargetTriggers targetTriggers;
        private StackedDividedDamageTriggerService stackedDividedDamageTriggerService;
        private TriggerTargetGroupContinuation continuation;

        @BeforeEach
        void setUp() {
            triggerHandler = mock(PermanentChoiceTriggerHandlerService.class);
            triggeredAbilityStackService = mock(TriggeredAbilityStackService.class);
            targetTriggers = mock(TargetTriggers.class);
            stackedDividedDamageTriggerService = mock(StackedDividedDamageTriggerService.class);
            continuation = new TriggerTargetGroupContinuation(gameQueryService, triggerHandler, playerInputService,
                    targetTriggers, provider(triggeredAbilityStackService),
                    provider(stackedDividedDamageTriggerService));
        }

        private PermanentChoiceContext.AttackTriggerTarget attackTrigger(MultiTargetConstraint constraint) {
            Card source = new Card();
            source.setMultiTargetConstraint(constraint);
            return new PermanentChoiceContext.AttackTriggerTarget(source, alice.getId(), List.of(), null, null, null,
                    null, null, 0, null, 0L);
        }

        @Test
        @DisplayName("An attack trigger with one target a player refuses two of one player's permanents")
        void onePerPlayerRefusesTwoOfOnePlayer() {
            Permanent first = permanent("Bear", bob.getId());
            Permanent second = permanent("Elf", bob.getId());

            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new MultiPermanentChoiceContext.AttackTriggerTargets(
                            attackTrigger(MultiTargetConstraint.ONE_PER_PLAYER), 0),
                    List.of(first.getId(), second.getId())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Must target exactly one permanent per player");
        }

        @Test
        @DisplayName("An attack trigger refuses fewer targets than its minimum")
        void attackTriggerRefusesTooFew() {
            var choice = new PendingInteraction.MultiPermanentChoice(alice.getId(),
                    List.of(UUID.randomUUID(), UUID.randomUUID()), 2,
                    new MultiPermanentChoiceContext.AttackTriggerTargets(attackTrigger(null), 1), "Targets");

            assertThatThrownBy(() -> ChoiceContinuationRegistry.requireMultiPermanentShape(choice, List.of()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Must select at least 1 permanent");
        }

        @Test
        @DisplayName("An attack trigger's targets go to the trigger machinery, which goes on by itself")
        void attackTriggerTargetsGoOn() {
            var context = new MultiPermanentChoiceContext.AttackTriggerTargets(attackTrigger(null), 0);

            Epilogue epilogue = continuation.apply(gameData, alice, context, List.of());

            verify(triggerHandler).handleAttackTrigger(gameData, List.of(), context);
            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A Saga chapter's players finish its parked ability and end asking the next \"you may\"")
        void sagaChapterPlayersFinishTheParkedAbility() {
            StackEntry parked = mock(StackEntry.class);
            StackEntry stacked = mock(StackEntry.class);
            when(triggeredAbilityStackService.finishParked(eq(gameData), eq(parked), any())).thenReturn(stacked);

            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.SagaChapterTargetSelection(null, alice.getId(), List.of(), null,
                            "I", 0, parked),
                    List.of(bob.getId()));

            verify(targetTriggers).checkTargetChoiceTriggers(gameData, stacked);
            assertThat(epilogue).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
        }

        @Test
        @DisplayName("A Saga chapter's creatures go on to how its counters are distributed")
        void sagaChapterCreaturesGoOnToTheDistribution() {
            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.SagaChapterCounterDistribution(null, alice.getId(), List.of(),
                            null, "II", CounterType.PLUS_ONE_PLUS_ONE, 2, null),
                    List.of(UUID.randomUUID()));

            verify(playerInputService).beginSagaChapterCounterAssignmentChoice(eq(gameData), eq(alice.getId()),
                    any(ChoiceContext.SagaChapterCounterAssignment.class));
            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A stacked divided ability's targets go on to the division")
        void stackedDividedTargetsGoOn() {
            var context = new MultiPermanentChoiceContext.StackedDividedDamageTargets(UUID.randomUUID(), null,
                    alice.getId(), 3, false, null, false);

            Epilogue epilogue = continuation.apply(gameData, alice, context, List.of(bob.getId()));

            verify(stackedDividedDamageTriggerService).handleTargetsChosen(gameData, List.of(bob.getId()), context);
            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }
    }

    @Nested
    @DisplayName("Cast and activation choices")
    class CastAndActivation {

        private CastSessionService castSessionService;
        private CastTargetSupport castTargetSupport;
        private AbilityActivationService abilityActivationService;
        private TargetTriggers targetTriggers;
        private CastStepMultiChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            castSessionService = mock(CastSessionService.class);
            castTargetSupport = mock(CastTargetSupport.class);
            abilityActivationService = mock(AbilityActivationService.class);
            targetTriggers = mock(TargetTriggers.class);
            continuation = new CastStepMultiChoiceContinuation(gameQueryService, gameLogService, playerInputService,
                    targetTriggers, provider(castSessionService), provider(castTargetSupport),
                    provider(abilityActivationService));
        }

        @Test
        @DisplayName("Teamwork's creatures must have the total power it names")
        void teamworkNeedsTotalPower() {
            Permanent bear = permanent("Bear", alice.getId());
            when(gameQueryService.getEffectivePower(gameData, bear)).thenReturn(2);

            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new MultiPermanentChoiceContext.CastStepCosts(null, null, 0, false, 3, false),
                    List.of(bear.getId())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("The creatures chosen must have total power 3 or greater");
        }

        @Test
        @DisplayName("A forage takes a Food alone, never a Food and graveyard cards")
        void forageRefusesAMix() {
            UUID food = UUID.randomUUID();
            UUID card = UUID.randomUUID();
            gameData.interaction.beginInteraction(new PendingInteraction.MultiPermanentChoice(alice.getId(),
                    List.of(food), List.of(), List.of(card), 2,
                    new MultiPermanentChoiceContext.CastStepCosts(null, null, 1, true), "Forage"));

            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new MultiPermanentChoiceContext.CastStepCosts(null, null, 1, true), List.of(food, card)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Choose a Food to sacrifice or three cards to exile to forage");
            continuation.validate(gameData, alice, new MultiPermanentChoiceContext.CastStepCosts(null, null, 1, true),
                    List.of(food));
        }

        @Test
        @DisplayName("An additional cost's objects make the cast again, which ends itself")
        void costsMakeTheCastAgain() {
            var context = new MultiPermanentChoiceContext.CastStepCosts(null, null, 0);

            Epilogue epilogue = continuation.apply(gameData, alice, context, List.of());

            verify(castSessionService).answerCosts(gameData, List.of(), context);
            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A convoke's creatures are checked against the cost, then make the cast again")
        void convokeIsCheckedThenCastAgain() {
            var context = new MultiPermanentChoiceContext.CastStepConvoke(null, 0, "{2}", 0, null, List.of());

            continuation.validate(gameData, alice, context, List.of());
            Epilogue epilogue = continuation.apply(gameData, alice, context, List.of());

            verify(castSessionService).validateConvoke(gameData, alice.getId(), context, List.of());
            verify(castSessionService).answerConvoke(gameData, List.of(), context);
            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A single target of a division gets the whole amount")
        void singleDivisionTargetGetsEverything() {
            UUID target = UUID.randomUUID();
            var context = new MultiPermanentChoiceContext.CastStepDivision(null, null, List.of(), null, 4, 1, false);

            Epilogue epilogue = continuation.apply(gameData, alice, context, List.of(target));

            verify(castSessionService).answerDivision(gameData, Map.of(target, 4), null);
            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A division refuses fewer targets than its minimum")
        void divisionRefusesTooFew() {
            var choice = new PendingInteraction.MultiPermanentChoice(alice.getId(), List.of(UUID.randomUUID()), 1,
                    new MultiPermanentChoiceContext.CastStepDivision(null, null, List.of(), null, 4, 1, false),
                    "Targets");

            assertThatThrownBy(() -> ChoiceContinuationRegistry.requireMultiPermanentShape(choice, List.of()))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("An activation's cost permanents are checked by the activation and make it again")
        void activationCostPermanents() {
            var context = new MultiPermanentChoiceContext.ActivatedAbilityCostPermanents(alice.getId());

            continuation.validate(gameData, alice, context, List.of());
            Epilogue epilogue = continuation.apply(gameData, alice, context, List.of());

            verify(abilityActivationService).validateActivatedAbilityCostPermanents(gameData, alice, List.of());
            verify(abilityActivationService).answerActivatedAbilityCostPermanents(gameData, alice, List.of());
            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A free cast's target group is checked and given to the cast")
        void freeCastTargetGroup() {
            var context = new MultiPermanentChoiceContext.FreeCastTargetGroup(null, 0);

            continuation.validate(gameData, alice, context, List.of());
            Epilogue epilogue = continuation.apply(gameData, alice, context, List.of());

            verify(castTargetSupport).validateGroupAnswer(gameData, context, List.of());
            verify(castTargetSupport).answerGroup(gameData, context, List.of());
            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("Targets chosen after an opponent's mode become the spell's targets")
        void targetsAfterOpponentModeBecomeTheSpellsTargets() {
            StackEntry spell = mock(StackEntry.class);
            UUID spellId = UUID.randomUUID();
            when(spell.isIdentifiedBy(spellId)).thenReturn(true);
            gameData.stack.add(spell);
            Permanent bear = permanent("Bear", bob.getId());

            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.TargetsAfterOpponentModeChoice(spellId, bob.getId(), null),
                    List.of(bear.getId()));

            verify(spell).setDeclaredTargetIds(List.of(bear.getId()));
            verify(targetTriggers).checkTargetChoiceTriggers(gameData, spell);
            assertThat(epilogue).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }
    }

    @Nested
    @DisplayName("Choices as a permanent is about to enter")
    class PreEntry {

        private PreEntryChoiceSupport preEntryChoiceSupport;
        private PreEntryMultiChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            preEntryChoiceSupport = mock(PreEntryChoiceSupport.class);
            continuation = new PreEntryMultiChoiceContinuation(provider(preEntryChoiceSupport));
        }

        @Test
        @DisplayName("An as-enters payment the permanents can't pay is refused")
        void invalidPaymentIsRefused() {
            var context = new MultiPermanentChoiceContext.AsEntersPayment(null, alice.getId(), null);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context, List.of()))
                    .isInstanceOf(IllegalStateException.class);
        }

        @Test
        @DisplayName("An as-enters payment resumes the paused entry, which ends itself")
        void paymentResumesTheEntry() {
            var context = new MultiPermanentChoiceContext.AsEntersPayment(null, alice.getId(), null);
            when(preEntryChoiceSupport.isValidAsEntersPayment(gameData, List.of(), context)).thenReturn(true);

            continuation.validate(gameData, alice, context, List.of());
            Epilogue epilogue = continuation.apply(gameData, alice, context, List.of());

            verify(preEntryChoiceSupport).completeAsEntersPayment(gameData, List.of(), context);
            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("The permanents whose counters are removed resume the paused entry")
        void counterRemovalResumesTheEntry() {
            var context = new MultiPermanentChoiceContext.RemoveAllCountersAsEntersForCounters(null, alice.getId(),
                    null);

            Epilogue epilogue = continuation.apply(gameData, alice, context, List.of());

            verify(preEntryChoiceSupport).completeCounterRemoval(gameData, List.of(), context);
            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }
    }

    @Nested
    @DisplayName("Untap step and upkeep choices")
    class TurnSteps {

        private PredicateEvaluationService predicateEvaluationService;
        private SimultaneousCounterSupport simultaneousCounterSupport;
        private TurnProgressionService turnProgressionService;
        private TurnStepMultiChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            predicateEvaluationService = mock(PredicateEvaluationService.class);
            simultaneousCounterSupport = mock(SimultaneousCounterSupport.class);
            turnProgressionService = mock(TurnProgressionService.class);
            continuation = new TurnStepMultiChoiceContinuation(gameQueryService, gameLogService,
                    predicateEvaluationService, permanentRemovalService, departureService, simultaneousCounterSupport,
                    mock(TapUntapSupport.class), turnProgressionService, provider(mock(ManaSpendRules.class)),
                    provider(mock(ResolutionCostPaymentService.class)));
        }

        @Test
        @DisplayName("Untap locks binding at once refuse more permanents than a lock allows")
        void untapLocksCapTheChoice() {
            Permanent first = permanent("Forest", alice.getId());
            Permanent second = permanent("Island", alice.getId());
            var context = new MultiPermanentChoiceContext.StaticOrbUntap(alice.getId(), null,
                    List.of(new StaticOrbEffect(1, null, false)), List.of());

            assertThatThrownBy(() -> continuation.validate(gameData, alice, context,
                    List.of(first.getId(), second.getId())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("At most 1 of these permanents can untap");
        }

        @Test
        @DisplayName("The permanents an untap lock lets untap resume the untap step, which goes on by itself")
        void untapLockResumesTheUntapStep() {
            Permanent forest = permanent("Forest", alice.getId());
            var context = new MultiPermanentChoiceContext.StaticOrbUntap(alice.getId(), null);

            Epilogue epilogue = continuation.apply(gameData, alice, context, List.of(forest.getId()));

            verify(turnProgressionService).resumeStaticOrbUntap(gameData, alice.getId(),
                    new HashSet<>(List.of(forest.getId())), null, List.of(), List.of());
            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("Paying to untap no creatures untaps none and keeps the priority passes")
        void payingForNoneUntapsNone() {
            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.PayManaPerCreatureUntap(alice.getId(), "{4}", null), List.of());

            verify(gameLogService).append(eq(gameData), any(GameLogEntry.class));
            assertThat(epilogue).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }

        @Test
        @DisplayName("Tetravus exiles the chosen tokens and gets that many +1/+1 counters")
        void tetravusExilesTokensForCounters() {
            Permanent tetravus = permanent("Tetravus", alice.getId());
            Permanent token = permanent("Tetravite", alice.getId());
            gameData.playerBattlefields.put(alice.getId(), new ArrayList<>(List.of(token)));
            gameData.sourceCreatedTokens.put(tetravus.getId(), new HashSet<>(Set.of(token.getId())));

            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.ExileTetraviteTokensPutCountersOnSource(tetravus.getId()),
                    List.of(token.getId()));

            verify(departureService).departNow(eq(gameData),
                    eq(DepartureBatch.moving(List.of(token), Destination.exile())), any());
            verify(simultaneousCounterSupport).putOn(gameData, null, tetravus, CounterType.PLUS_ONE_PLUS_ONE, 1,
                    alice.getId());
            assertThat(gameData.sourceCreatedTokens.get(tetravus.getId())).isEmpty();
            assertThat(epilogue).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }
    }

    @Nested
    @DisplayName("Resolving effects that ask one player or pass at a time")
    class ResolvingEffects {

        private VoteEffectHandler voteEffectHandler;
        private RaidingPartyEffectHandler raidingPartyEffectHandler;
        private EquipoiseSupport equipoiseSupport;
        private CulturalExchangeSupport culturalExchangeSupport;
        private PutMatchingPermanentsOnTopOfOwnersLibrariesEffectHandler putOnTopHandler;
        private ResolvingEffectMultiChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            voteEffectHandler = mock(VoteEffectHandler.class);
            raidingPartyEffectHandler = mock(RaidingPartyEffectHandler.class);
            equipoiseSupport = mock(EquipoiseSupport.class);
            culturalExchangeSupport = mock(CulturalExchangeSupport.class);
            putOnTopHandler = mock(PutMatchingPermanentsOnTopOfOwnersLibrariesEffectHandler.class);
            continuation = new ResolvingEffectMultiChoiceContinuation(gameQueryService, permanentRemovalService,
                    putOnTopHandler, voteEffectHandler, culturalExchangeSupport, equipoiseSupport,
                    raidingPartyEffectHandler);
        }

        private MultiPermanentChoiceContext.ObjectVoteChoice vote() {
            return new MultiPermanentChoiceContext.ObjectVoteChoice(alice.getId(), List.of(), List.of(), "",
                    List.of(), false, false, false, "Council's Judgment");
        }

        @Test
        @DisplayName("A vote that asks the next voter goes no further")
        void voteAskingTheNextVoterStops() {
            awaitSomething();

            Epilogue epilogue = continuation.apply(gameData, alice, vote(), List.of(UUID.randomUUID()));

            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("A vote's last vote ends keeping the priority passes")
        void lastVoteEnds() {
            UUID candidate = UUID.randomUUID();

            Epilogue epilogue = continuation.apply(gameData, bob, vote(), List.of(candidate));

            verify(voteEffectHandler).completeObjectVote(eq(gameData), eq(bob.getId()), eq(List.of(candidate)),
                    any());
            assertThat(epilogue).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }

        @Test
        @DisplayName("A vote that must be cast refuses voting for no candidate")
        void voteRefusesNone() {
            var choice = new PendingInteraction.MultiPermanentChoice(alice.getId(), List.of(UUID.randomUUID()), 1,
                    vote(), "Vote");

            assertThatThrownBy(() -> ChoiceContinuationRegistry.requireMultiPermanentShape(choice, List.of()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Must select exactly 1 permanent");
        }

        @Test
        @DisplayName("Raiding Party refuses a creature that has become tapped")
        void raidingPartyRefusesATappedCreature() {
            Permanent knight = permanent("Knight", alice.getId());
            knight.tap();
            when(gameQueryService.isCreature(gameData, knight)).thenReturn(true);
            when(gameQueryService.hasColor(gameData, knight, CardColor.WHITE)).thenReturn(true);

            assertThatThrownBy(() -> continuation.validate(gameData, alice,
                    new MultiPermanentChoiceContext.RaidingPartyTapChoice(List.of(alice.getId()), 0, List.of(),
                            "Raiding Party"), List.of(knight.getId())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("A selected permanent is no longer an untapped white creature you control");
        }

        @Test
        @DisplayName("Raiding Party, once nothing more is asked, removes unattached Auras and checks state-based "
                + "actions")
        void raidingPartyEnds() {
            var context = new MultiPermanentChoiceContext.RaidingPartyPlainsChoice(List.of(alice.getId()), 0,
                    List.of(), List.of(), "Raiding Party");

            Epilogue epilogue = continuation.apply(gameData, alice, context, List.of());

            verify(raidingPartyEffectHandler).completePlainsChoice(gameData, List.of(), context);
            verify(permanentRemovalService).removeOrphanedAuras(gameData);
            assertThat(epilogue).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }

        @Test
        @DisplayName("Raiding Party asking the next player goes no further")
        void raidingPartyAskingMoreStops() {
            awaitSomething();

            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.RaidingPartyTapChoice(List.of(alice.getId()), 0, List.of(),
                            "Raiding Party"), List.of());

            verify(permanentRemovalService, never()).removeOrphanedAuras(gameData);
            assertThat(epilogue).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("Equipoise, Cultural Exchange and ordering on top hand the answer to their effect")
        void effectsTakeTheAnswer() {
            var equipoise = new MultiPermanentChoiceContext.EquipoisePhaseOut(null, alice.getId(), bob.getId(), null);
            var exchange = new MultiPermanentChoiceContext.CulturalExchange(null, alice.getId(), alice.getId(),
                    bob.getId(), List.of(), true);
            var onTop = new MultiPermanentChoiceContext.PutPermanentsOnTopOfOwnersLibraries(List.of(), List.of(),
                    "Source");

            assertThat(continuation.apply(gameData, alice, equipoise, List.of())).isEqualTo(Epilogue.NONE);
            assertThat(continuation.apply(gameData, alice, exchange, List.of())).isEqualTo(Epilogue.NONE);
            assertThat(continuation.apply(gameData, alice, onTop, List.of())).isEqualTo(Epilogue.NONE);
            verify(equipoiseSupport).handleChosen(gameData, List.of(), equipoise);
            verify(culturalExchangeSupport).completeChoice(gameData, List.of(), exchange);
            verify(putOnTopHandler).completeChoice(gameData, List.of(), onTop);
        }

        @Test
        @DisplayName("Equipoise phases out exactly as many permanents as it asks")
        void equipoiseTakesExactlyTheCount() {
            var choice = new PendingInteraction.MultiPermanentChoice(alice.getId(),
                    List.of(UUID.randomUUID(), UUID.randomUUID()), 2,
                    new MultiPermanentChoiceContext.EquipoisePhaseOut(null, alice.getId(), bob.getId(), null),
                    "Phase out");

            assertThatThrownBy(() -> ChoiceContinuationRegistry.requireMultiPermanentShape(choice,
                    List.of(choice.validIds().getFirst())))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Must select exactly 2 permanents");
        }
    }

    @Nested
    @DisplayName("Separating permanents into piles")
    class Piles {

        private SeparateIntoPilesEffectHandler separateIntoPiles;
        private RagingRiverEffectHandler ragingRiver;
        private BendOrBreakEffectHandler bendOrBreak;
        private WhimsOfTheFatesEffectHandler whims;
        private PileSeparationContinuation continuation;

        @BeforeEach
        void setUp() {
            separateIntoPiles = mock(SeparateIntoPilesEffectHandler.class);
            ragingRiver = mock(RagingRiverEffectHandler.class);
            bendOrBreak = mock(BendOrBreakEffectHandler.class);
            whims = mock(WhimsOfTheFatesEffectHandler.class);
            continuation = new PileSeparationContinuation(separateIntoPiles, ragingRiver, bendOrBreak, whims);
        }

        @Test
        @DisplayName("Each pile separation hands its pile to its effect, which goes on by itself")
        void separationsGoOn() {
            List<UUID> pile = List.of(UUID.randomUUID());

            assertThat(continuation.apply(gameData, alice, new MultiPermanentChoiceContext.PileSeparation(), pile))
                    .isEqualTo(Epilogue.NONE);
            assertThat(continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.RagingRiverPileSeparation(), pile)).isEqualTo(Epilogue.NONE);
            assertThat(continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.BendOrBreakLandSeparation(), pile)).isEqualTo(Epilogue.NONE);
            verify(separateIntoPiles).completeSeparation(gameData, pile);
            verify(ragingRiver).completeDefendingPlayerChoice(gameData, pile);
            verify(bendOrBreak).completeLandSeparation(gameData, pile);
        }

        @Test
        @DisplayName("Whims of the Fates's pile ends checking state-based actions")
        void whimsEndsWithStateBasedActions() {
            Epilogue epilogue = continuation.apply(gameData, alice,
                    new MultiPermanentChoiceContext.WhimsOfTheFatesPileSelection(), List.of());

            verify(whims).completePileSelection(gameData, List.of());
            assertThat(epilogue).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }
    }

    @Nested
    @DisplayName("Taking the answer")
    class TakingTheAnswer {

        @Test
        @DisplayName("An answer with no multi-permanent choice awaited is refused")
        void noChoiceAwaitedIsRefused() {
            var service = new MultiPermanentChoiceHandlerService(mock(ChoiceContinuationRegistry.class));

            assertThatThrownBy(() -> service.handleMultiplePermanentsChosen(gameData, alice, List.of()))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("Not awaiting multi-permanent choice");
        }

        @Test
        @DisplayName("No ids at all are answered as choosing none, through the choice continuation registry")
        void nullIdsAreNone() {
            ChoiceContinuationRegistry registry = mock(ChoiceContinuationRegistry.class);
            var choice = new PendingInteraction.MultiPermanentChoice(alice.getId(), List.of(), 0,
                    new MultiPermanentChoiceContext.PileSeparation(), "Piles");
            gameData.interaction.beginInteraction(choice);

            new MultiPermanentChoiceHandlerService(registry).handleMultiplePermanentsChosen(gameData, alice, null);

            verify(registry).completeMultiPermanent(gameData, alice, choice, List.of());
        }
    }
}
