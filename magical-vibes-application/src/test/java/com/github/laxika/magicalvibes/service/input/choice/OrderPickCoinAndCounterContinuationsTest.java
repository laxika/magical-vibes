package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CombatDamageAssignmentMode;
import com.github.laxika.magicalvibes.model.effect.ExileEachTargetPermanentThenRevealUntilSharedCardTypeEffect;
import com.github.laxika.magicalvibes.model.replacement.DamageEvent;
import com.github.laxika.magicalvibes.model.replacement.LifeGainEvent;
import com.github.laxika.magicalvibes.model.text.ChoiceOption;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.combat.CombatDamageService;
import com.github.laxika.magicalvibes.service.combat.CombatResult;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.service.effect.entryfx.FlipCoinOnEnterEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.CoinFlipService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DamageSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentControlSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.PermanentCounterSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.SimultaneousCounterSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.RemoveTimeCounterFromExiledCardEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.RemoveUpToCountersFromAllPermanentsEffectHandler;
import com.github.laxika.magicalvibes.service.effect.normalfx.TimeTravelService;
import com.github.laxika.magicalvibes.service.effect.normalfx.TokenCopySupport;
import com.github.laxika.magicalvibes.service.effect.replacement.mana.LandManaReplacementService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardArrangementService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.replacement.ReplacementOrderService;
import com.github.laxika.magicalvibes.service.state.StateBasedActionService;
import com.github.laxika.magicalvibes.service.turn.TurnProgressionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("Order, pick, coin flip and counter continuations")
class OrderPickCoinAndCounterContinuationsTest {

    private GameData gameData;
    private Player alice;

    @BeforeEach
    void setUp() {
        alice = new Player(UUID.randomUUID(), "Alice");
        gameData = new GameData(UUID.randomUUID(), "test-game", alice.getId(), "Alice");
    }

    private ListAnswer answer(ChoiceContext context, List<String> keys, String key) {
        return ListAnswer.of(new PendingInteraction.ColorChoice(alice.getId(), null, null, context, keys, "Choose"),
                key);
    }

    @Nested
    @DisplayName("Trigger order")
    class TriggerOrder {

        private InteractionHandlerRegistry interactionHandlerRegistry;
        private TriggerOrderContinuation continuation;

        @BeforeEach
        void setUp() {
            interactionHandlerRegistry = mock(InteractionHandlerRegistry.class);
            continuation = new TriggerOrderContinuation(interactionHandlerRegistry);
        }

        private StackEntry spell(String name) {
            Card card = new Card();
            card.setName(name);
            return new StackEntry(StackEntryType.INSTANT_SPELL, card, alice.getId(), name,
                    new ArrayList<CardEffect>());
        }

        @Test
        @DisplayName("A pick with more than one object left asks for the next one with the rest renumbered")
        void asksForTheNextObject() {
            List<UUID> ids = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
            var order = new ChoiceContext.TriggerOrder(ids, List.of());

            Epilogue ending = continuation.apply(gameData, alice, order,
                    answer(order, List.of("1: A", "2: B", "3: C"), "2: B"));

            assertThat(ending).isEqualTo(Epilogue.NONE);
            ArgumentCaptor<PendingInteraction> next = ArgumentCaptor.forClass(PendingInteraction.class);
            verify(interactionHandlerRegistry).begin(eq(gameData), next.capture());
            var choice = (PendingInteraction.ColorChoice) next.getValue();
            assertThat(choice.context()).isEqualTo(
                    new ChoiceContext.TriggerOrder(List.of(ids.get(0), ids.get(2)), List.of(ids.get(1))));
            assertThat(choice.keys()).containsExactly("1: A", "2: C");
        }

        @Test
        @DisplayName("The last pick puts the objects on the stack in the chosen order, bottom first")
        void lastPickReordersTheStack() {
            StackEntry first = spell("First");
            StackEntry second = spell("Second");
            gameData.stack.add(first);
            gameData.stack.add(second);
            var order = new ChoiceContext.TriggerOrder(
                    List.of(first.getTargetableId(), second.getTargetableId()), List.of());

            Epilogue ending = continuation.apply(gameData, alice, order,
                    answer(order, List.of("1: First", "2: Second"), "2: Second"));

            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            assertThat(gameData.stack).containsExactly(second, first);
        }

        @Test
        @DisplayName("A plain option is renumbered and stays its own key")
        void plainOptionIsRenumberedAsItsOwnKey() {
            ChoiceOption renumbered = TriggerOrderContinuation.renumberedTriggerOption(
                    ChoiceOption.plain("3: Soul Warden's ability"), 1);

            assertThat(renumbered).isEqualTo(ChoiceOption.plain("1: Soul Warden's ability"));
        }

        @Test
        @DisplayName("An option naming a face-down permanent keeps its key and its reference")
        void objectOptionKeepsItsKeyAndReference() {
            UUID controller = UUID.randomUUID();
            Card card = new Card();
            card.setName("Exalted Angel");
            ChoiceOption option = new ChoiceOption("copy-2", GameText.builder().text("2: Fling targeting ")
                    .ref(new GameText.ObjectRef(card, "a face-down permanent", Set.of(controller))).build());

            ChoiceOption renumbered = TriggerOrderContinuation.renumberedTriggerOption(option, 1);

            assertThat(renumbered.key()).isEqualTo("copy-2");
            assertThat(renumbered.label().renderFor(controller)).isEqualTo("1: Fling targeting Exalted Angel");
            assertThat(renumbered.label().renderPublic()).isEqualTo("1: Fling targeting a face-down permanent");
        }
    }

    @Nested
    @DisplayName("Sequential picks")
    class SequentialPicks {

        @Test
        @DisplayName("A permanent replacement pick is written into the paused effect, which resolves again")
        void permanentReplacementOrderRewritesThePausedEffect() {
            UUID chosen = UUID.randomUUID();
            StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), alice.getId(), "spell",
                    new ArrayList<>(List.of(new ExileEachTargetPermanentThenRevealUntilSharedCardTypeEffect(
                            List.of(), null))));
            gameData.pendingEffectResolutionEntry = entry;
            gameData.pendingEffectResolutionIndex = 0;
            gameData.rerunCurrentEffectAfterInteraction = true;
            var order = new ChoiceContext.PermanentReplacementOrder(List.of(UUID.randomUUID(), chosen));

            Epilogue ending = new PermanentReplacementOrderContinuation().apply(gameData, alice, order,
                    answer(order, List.of("1: A", "2: B"), "2: B"));

            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            assertThat(((ExileEachTargetPermanentThenRevealUntilSharedCardTypeEffect)
                    entry.getEffectsToResolve().getFirst()).selectedPermanentId()).isEqualTo(chosen);
            assertThat(gameData.rerunCurrentEffectAfterInteraction).isFalse();
        }

        @Test
        @DisplayName("A graveyard arrangement pick ends with nothing while the next card is asked")
        void graveyardArrangementAsksAgain() {
            GraveyardArrangementService service = mock(GraveyardArrangementService.class);
            var arrangement = new ChoiceContext.GraveyardArrangement(alice.getId(),
                    List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID()), List.of());
            when(service.answer(gameData, alice.getId(), arrangement, 1)).thenReturn(false);

            Epilogue ending = new GraveyardArrangementContinuation(service).apply(gameData, alice, arrangement,
                    answer(arrangement, List.of("A", "B", "C"), "B"));

            assertThat(ending).isEqualTo(Epilogue.NONE);
        }

        @Test
        @DisplayName("The last graveyard arrangement pick ends as the default does")
        void graveyardArrangementCompletes() {
            GraveyardArrangementService service = mock(GraveyardArrangementService.class);
            var arrangement = new ChoiceContext.GraveyardArrangement(alice.getId(),
                    List.of(UUID.randomUUID(), UUID.randomUUID()), List.of());
            when(service.answer(gameData, alice.getId(), arrangement, 0)).thenReturn(true);

            Epilogue ending = new GraveyardArrangementContinuation(service).apply(gameData, alice, arrangement,
                    answer(arrangement, List.of("A", "B"), "A"));

            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
        }

        @Test
        @DisplayName("A ransom counter pick publishes the state while more are asked and checks state once paid")
        void resolutionCostCounterRemoval() {
            ResolutionCostPaymentService service = mock(ResolutionCostPaymentService.class);
            var continuation = new ResolutionCostCounterRemovalContinuation(service);
            var removal = new ChoiceContext.ResolutionCostCounterRemoval(alice.getId(), null, UUID.randomUUID(), 2,
                    java.util.Map.of(), List.of());
            when(service.completeCounterRemoval(gameData, "a", removal)).thenReturn(false);
            when(service.completeCounterRemoval(gameData, "b", removal)).thenReturn(true);

            assertThat(continuation.apply(gameData, alice, removal, answer(removal, List.of("a", "b"), "a")))
                    .isEqualTo(Epilogue.PUBLISH_STATE);
            assertThat(continuation.apply(gameData, alice, removal, answer(removal, List.of("a", "b"), "b")))
                    .isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }
    }

    @Nested
    @DisplayName("Combat damage choices")
    class CombatDamageChoices {

        private CombatDamageService combatDamageService;
        private TurnProgressionService turnProgressionService;
        private CombatDamageChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            combatDamageService = mock(CombatDamageService.class);
            turnProgressionService = mock(TurnProgressionService.class);
            continuation = new CombatDamageChoiceContinuation(combatDamageService, turnProgressionService);
        }

        @Test
        @DisplayName("The assignment mode is recorded and the damage step deals its damage, ending the answer")
        void assignmentModeDealsTheDamage() {
            UUID creatureId = UUID.randomUUID();
            CombatResult result = mock(CombatResult.class);
            when(combatDamageService.resolveCombatDamage(gameData)).thenReturn(result);
            var choice = new ChoiceContext.CombatDamageAssignmentModeChoice(creatureId, alice.getId());

            Epilogue ending = continuation.apply(gameData, alice, choice, answer(choice,
                    List.of(ChoiceContext.CombatDamageAssignmentModeChoice.MANA_VALUE,
                            ChoiceContext.CombatDamageAssignmentModeChoice.TOUGHNESS),
                    ChoiceContext.CombatDamageAssignmentModeChoice.TOUGHNESS));

            assertThat(ending).isEqualTo(Epilogue.NONE);
            assertThat(gameData.combatDamageAssignmentModeChoices)
                    .containsEntry(creatureId, CombatDamageAssignmentMode.TOUGHNESS);
            verify(turnProgressionService).handleCombatResult(result, gameData);
        }

        @Test
        @DisplayName("A shared prevention pick is checked before the prompt is cleared")
        void sharedPreventionPickIsValidated() {
            UUID recipient = UUID.randomUUID();
            var choice = new ChoiceContext.CombatSharedDamagePreventionChoice(UUID.randomUUID(), UUID.randomUUID(),
                    alice.getId(), 1, List.of(recipient), java.util.Map.of(recipient, 2));
            when(combatDamageService.checkSharedCombatPreventionChoice(gameData, choice, "x"))
                    .thenThrow(new IllegalArgumentException("Invalid prevention recipient"));

            assertThatThrownBy(() -> continuation.validate(gameData, alice, choice,
                    answer(choice, List.of("x"), "x")))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("The damage step deals its damage only once the last shared prevention point is recorded")
        void sharedPreventionDealsDamageOnlyWhenComplete() {
            UUID recipient = UUID.randomUUID();
            var choice = new ChoiceContext.CombatSharedDamagePreventionChoice(UUID.randomUUID(), UUID.randomUUID(),
                    alice.getId(), 2, List.of(recipient), java.util.Map.of(recipient, 2));
            String key = recipient.toString();
            when(combatDamageService.completeSharedCombatPreventionChoice(gameData, choice, key)).thenReturn(false);

            Epilogue ending = continuation.apply(gameData, alice, choice, answer(choice, List.of(key), key));

            assertThat(ending).isEqualTo(Epilogue.NONE);
            verify(combatDamageService, never()).resolveCombatDamage(any());
        }
    }

    @Nested
    @DisplayName("Coin flip results")
    class CoinFlipResults {

        private CoinFlipService coinFlipService;
        private CoinFlipResultContinuation continuation;

        @BeforeEach
        void setUp() {
            coinFlipService = mock(CoinFlipService.class);
            continuation = new CoinFlipResultContinuation(coinFlipService, mock(FlipCoinOnEnterEffectHandler.class),
                    mock(GameQueryService.class), mock(BattlefieldEntryService.class));
        }

        private ListAnswer heads(ChoiceContext context) {
            return answer(context, List.of(ChoiceContext.CoinFlipResultChoice.HEADS,
                    ChoiceContext.CoinFlipResultChoice.TAILS), ChoiceContext.CoinFlipResultChoice.HEADS);
        }

        @Test
        @DisplayName("A flip whose result is no longer awaited is refused before the prompt is cleared")
        void refusesAFlipAlreadyChosen() {
            var choice = new ChoiceContext.CoinFlipResultChoice(alice.getId(), 0);
            when(coinFlipService.canChooseResult(gameData, 0)).thenReturn(false);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, choice, heads(choice)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("That coin flip's result was already chosen");
        }

        @Test
        @DisplayName("The kept result is recorded and the next flip's result is asked")
        void asksTheNextFlip() {
            var choice = new ChoiceContext.CoinFlipResultChoice(alice.getId(), 0);
            when(coinFlipService.beginNextResultChoice(gameData)).thenReturn(true);

            assertThat(continuation.apply(gameData, alice, choice, heads(choice))).isEqualTo(Epilogue.NONE);
            verify(coinFlipService).chooseResult(gameData, 0, true);
        }

        @Test
        @DisplayName("With every result kept and nothing to complete again, the stopped effect is done")
        void endsWhenEveryResultIsKept() {
            var choice = new ChoiceContext.CoinFlipResultChoice(alice.getId(), 0);
            gameData.rerunCurrentEffectAfterInteraction = true;

            assertThat(continuation.apply(gameData, alice, choice, heads(choice)))
                    .isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            assertThat(gameData.rerunCurrentEffectAfterInteraction).isFalse();
        }

        @Test
        @DisplayName("An entering permanent's kept result lets its entry go on, then checks state")
        void entryResultGoesOn() {
            var choice = new ChoiceContext.EntryCoinFlipResultChoice(UUID.randomUUID(), alice.getId(), new Card(),
                    null, false, 0, 0, false, List.of(), List.of(), List.of());

            assertThat(continuation.apply(gameData, alice, choice, heads(choice)))
                    .isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }
    }

    @Nested
    @DisplayName("Counter choices")
    class CounterChoices {

        private GameQueryService gameQueryService;
        private PermanentCounterSupport permanentCounterSupport;
        private SimultaneousCounterSupport simultaneousCounterSupport;
        private StateBasedActionService stateBasedActionService;
        private RemoveUpToCountersFromAllPermanentsEffectHandler removeUpTo;
        private TimeTravelService timeTravelService;
        private CounterChoiceContinuation continuation;

        @BeforeEach
        void setUp() {
            gameQueryService = mock(GameQueryService.class);
            permanentCounterSupport = mock(PermanentCounterSupport.class);
            simultaneousCounterSupport = mock(SimultaneousCounterSupport.class);
            stateBasedActionService = mock(StateBasedActionService.class);
            removeUpTo = mock(RemoveUpToCountersFromAllPermanentsEffectHandler.class);
            timeTravelService = mock(TimeTravelService.class);
            continuation = new CounterChoiceContinuation(gameQueryService, permanentCounterSupport,
                    simultaneousCounterSupport, mock(GameLogService.class), mock(PlayerInputService.class),
                    stateBasedActionService, mock(RemoveTimeCounterFromExiledCardEffectHandler.class), removeUpTo,
                    timeTravelService);
        }

        @Test
        @DisplayName("A counter label naming none of the record's kinds is refused before the prompt is cleared")
        void refusesUnknownCounterLabel() {
            var choice = new ChoiceContext.RemoveOneCounterChoice(UUID.randomUUID(), alice.getId(), "Source",
                    List.of(CounterType.CHARGE), false);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, choice,
                    answer(choice, List.of("time counters"), "time counters")))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("Unknown counter type: time counters");
        }

        @Test
        @DisplayName("Removing one counter takes it off the target and checks state-based actions")
        void removesOneCounter() {
            Permanent target = new Permanent(new Card());
            target.setCounterCount(CounterType.CHARGE, 2);
            when(gameQueryService.findPermanentById(gameData, target.getId())).thenReturn(target);
            var choice = new ChoiceContext.RemoveOneCounterChoice(target.getId(), alice.getId(), "Source",
                    List.of(CounterType.CHARGE), false);

            Epilogue ending = continuation.apply(gameData, alice, choice,
                    answer(choice, choice.options(), "charge counters"));

            assertThat(ending).isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
            verify(permanentCounterSupport).removeCounterFromPermanent(gameData, target, CounterType.CHARGE, 1);
        }

        @Test
        @DisplayName("A removal amount outside what the removal allows is refused before the prompt is cleared")
        void refusesRemovalAmountOutOfRange() {
            var choice = new ChoiceContext.MoveCountersAmountChoice(List.of(new ChoiceContext.CounterMoveSlot(
                    UUID.randomUUID(), null, CounterType.CHARGE)), 0, List.of(), "Source");
            org.mockito.Mockito.doThrow(new IllegalArgumentException("Choose between 0 and 1 counters"))
                    .when(removeUpTo).checkAnswer(gameData, choice, 3);

            assertThatThrownBy(() -> continuation.validate(gameData, alice, choice,
                    answer(choice, List.of("0", "1", "3"), "3")))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("A time travel action asked again ends with nothing; the last keeps the priority passes")
        void timeTravelEndings() {
            var choice = new ChoiceContext.TimeTravelActionChoice(alice.getId(), "Source", List.of(), 0,
                    List.of());
            ListAnswer skip = answer(choice, ChoiceContext.TimeTravelActionChoice.OPTIONS,
                    ChoiceContext.TimeTravelActionChoice.SKIP);
            when(timeTravelService.completeChoice(eq(gameData), anyString(), eq(choice))).thenReturn(true, false);

            assertThat(continuation.apply(gameData, alice, choice, skip)).isEqualTo(Epilogue.NONE);
            assertThat(continuation.apply(gameData, alice, choice, skip))
                    .isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS_KEEPING_PASSES);
        }

        @Test
        @DisplayName("A skipped counter action checks no state and ends as the default does")
        void skippedActionEnds() {
            var choice = new ChoiceContext.AdjustChosenCounterActionChoice(UUID.randomUUID(),
                    com.github.laxika.magicalvibes.model.Zone.BATTLEFIELD, alice.getId(), "Source",
                    CounterType.CHARGE, true);

            Epilogue ending = continuation.apply(gameData, alice, choice,
                    answer(choice, choice.options(), ChoiceContext.AdjustChosenCounterActionChoice.SKIP));

            assertThat(ending).isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            verify(stateBasedActionService, never()).performStateBasedActions(any());
            verify(simultaneousCounterSupport, never()).putOn(any(), any(), any(), any(), anyInt(), any());
        }
    }

    @Nested
    @DisplayName("Replacement effect order")
    class ReplacementEffectOrder {

        private DamageSupport damageSupport;
        private ReplacementOrderService replacementOrderService;
        private LifeSupport lifeSupport;
        private DrawService drawService;
        private ReplacementEffectOrderContinuation continuation;

        @BeforeEach
        void setUp() {
            damageSupport = mock(DamageSupport.class);
            drawService = mock(DrawService.class);
            replacementOrderService = mock(ReplacementOrderService.class);
            lifeSupport = mock(LifeSupport.class);
            continuation = new ReplacementEffectOrderContinuation(damageSupport, replacementOrderService,
                    mock(LandManaReplacementService.class), mock(ChosenManaContinuation.class),
                    mock(ManaColorChoiceContinuation.class), lifeSupport, mock(GraveyardService.class),
                    mock(TokenCopySupport.class), mock(PermanentControlSupport.class),
                    mock(ManaChoiceSupport.class), drawService);
        }

        @Test
        @DisplayName("A draw goes on in the draw service")
        void drawGoesOnInTheDrawService() {
            var order = orderOf(com.github.laxika.magicalvibes.model.replacement.DrawEvent.of(alice.getId(), Set.of()));

            assertThat(continuation.apply(gameData, alice, order, answer(order, List.of("k"), "k")))
                    .isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            verify(drawService).answerReplacementOrder(gameData, order, "k");
        }

        private ChoiceContext.ReplacementEffectOrder orderOf(com.github.laxika.magicalvibes.model.replacement.ReplacementEvent event) {
            return new ChoiceContext.ReplacementEffectOrder(event, List.of(), List.of());
        }

        @Test
        @DisplayName("Combat damage continues the damage step, which checks state-based actions itself")
        void combatDamageLeavesStateToTheStep() {
            DamageEvent damage = mock(DamageEvent.class);
            when(damage.combat()).thenReturn(true);
            var order = orderOf(damage);

            assertThat(continuation.apply(gameData, alice, order, answer(order, List.of("k"), "k")))
                    .isEqualTo(Epilogue.MAY_THEN_AUTO_PASS);
            verify(damageSupport).answerReplacementOrder(gameData, order, "k");
        }

        @Test
        @DisplayName("Other damage checks state-based actions once it is dealt")
        void noncombatDamageChecksState() {
            DamageEvent damage = mock(DamageEvent.class);
            var order = orderOf(damage);

            assertThat(continuation.apply(gameData, alice, order, answer(order, List.of("k"), "k")))
                    .isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
        }

        @Test
        @DisplayName("An event with another effect still to order only publishes the state")
        void anotherEffectToOrderPublishes() {
            LifeGainEvent gain = new LifeGainEvent(alice.getId(), 3, Set.of(), GameText.plain("Source"), null,
                    null, null, false, false);
            var order = orderOf(gain);
            when(replacementOrderService.answer(gameData, order, "k"))
                    .thenReturn(new ReplacementOrderService.Outcome.Prompted<>());

            assertThat(continuation.apply(gameData, alice, order, answer(order, List.of("k"), "k")))
                    .isEqualTo(Epilogue.PUBLISH_STATE);
            verify(lifeSupport, never()).completeGainLife(any(), any());
        }

        @Test
        @DisplayName("A completed life gain happens and checks state-based actions")
        void completedLifeGainHappens() {
            LifeGainEvent gain = new LifeGainEvent(alice.getId(), 3, Set.of(), GameText.plain("Source"), null,
                    null, null, false, false);
            var order = orderOf(gain);
            when(replacementOrderService.answer(gameData, order, "k"))
                    .thenReturn(new ReplacementOrderService.Outcome.Completed<>(gain));

            assertThat(continuation.apply(gameData, alice, order, answer(order, List.of("k"), "k")))
                    .isEqualTo(Epilogue.SBA_MAY_THEN_AUTO_PASS);
            verify(lifeSupport).completeGainLife(gameData, gain);
        }
    }
}
