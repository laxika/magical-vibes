package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MayChoicePlayer;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RepeatEffectHandlerTest {

    private static final CardEffect DRAW = new DrawCardEffect(1);

    @Mock private AmountEvaluationService amountEvaluationService;
    @Mock private GameQueryService gameQueryService;
    @Mock private SubjectResolutionService subjectResolutionService;

    private RepeatEffectHandler handler;
    private GameData gd;
    private UUID activeId;
    private UUID otherId;

    @BeforeEach
    void setUp() {
        handler = new RepeatEffectHandler(amountEvaluationService, gameQueryService, subjectResolutionService);
        activeId = UUID.randomUUID();
        otherId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", activeId, "Player1");
        for (UUID playerId : List.of(activeId, otherId)) {
            gd.orderedPlayerIds.add(playerId);
            gd.playerIds.add(playerId);
        }
        gd.activePlayerId = otherId;
    }

    private StackEntry resolving(CardEffect repeat) {
        StackEntry entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), activeId, "Source",
                new ArrayList<>(List.of(repeat)));
        entry.setResolvingEffectIndex(0);
        return entry;
    }

    @Nested
    @DisplayName("A fixed number of times")
    class Times {

        @Test
        @DisplayName("Puts the effect that many times right after the repeat")
        void insertsTheEvaluatedNumberOfRepetitions() {
            RepeatEffect repeat = new RepeatEffect(new Fixed(3), DRAW);
            StackEntry entry = resolving(repeat);
            when(amountEvaluationService.evaluate(eq(gd), eq(new Fixed(3)), any())).thenReturn(3);

            handler.resolve(gd, entry, repeat);

            assertThat(entry.getEffectsToResolve()).containsExactly(repeat, DRAW, DRAW, DRAW);
        }

        @Test
        @DisplayName("Puts nothing for zero repetitions")
        void insertsNothingForZero() {
            RepeatEffect repeat = new RepeatEffect(new Fixed(0), DRAW);
            StackEntry entry = resolving(repeat);
            when(amountEvaluationService.evaluate(eq(gd), eq(new Fixed(0)), any())).thenReturn(0);

            handler.resolve(gd, entry, repeat);

            assertThat(entry.getEffectsToResolve()).containsExactly(repeat);
        }
    }

    @Nested
    @DisplayName("Adding up")
    class AddingUp {

        @Test
        @DisplayName("The repetitions' steps of its kind add up until the loop ends, then replace again")
        void stepsAddUpUntilTheLoopEnds() {
            RepeatEffect repeat = RepeatEffect.addingUp(new Fixed(2), StepKind.MANIFEST, DRAW);
            StackEntry entry = resolving(repeat);
            when(amountEvaluationService.evaluate(eq(gd), eq(new Fixed(2)), any())).thenReturn(2);
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();
            entry.recordStep(StepKind.MANIFEST, StepOutcome.ofObjects(List.of(UUID.randomUUID()), List.of()));

            handler.resolve(gd, entry, repeat);

            RepeatEffect end = new RepeatEffect(new RepeatEffect.AddingUpEnds(StepKind.MANIFEST), null);
            assertThat(entry.getEffectsToResolve()).containsExactly(repeat, DRAW, DRAW, end);
            entry.recordStep(StepKind.MANIFEST, StepOutcome.NONE);
            entry.recordStep(StepKind.MANIFEST, StepOutcome.ofObjects(List.of(first), List.of(activeId)));
            entry.recordStep(StepKind.MANIFEST, StepOutcome.NONE);
            entry.recordStep(StepKind.MANIFEST, StepOutcome.ofObjects(List.of(second), List.of(activeId)));
            assertThat(entry.getResolutionResults().outcome(StepKind.MANIFEST).objectIds())
                    .containsExactly(first, second);

            entry.setResolvingEffectIndex(3);
            handler.resolve(gd, entry, end);
            entry.recordStep(StepKind.MANIFEST, StepOutcome.NONE);

            assertThat(entry.getResolutionResults().outcome(StepKind.MANIFEST).happened()).isFalse();
        }

        @Test
        @DisplayName("Zero repetitions leave an empty step of its kind")
        void zeroRepetitionsLeaveAnEmptyStep() {
            RepeatEffect repeat = RepeatEffect.addingUp(new Fixed(0), StepKind.MANIFEST, DRAW);
            StackEntry entry = resolving(repeat);
            when(amountEvaluationService.evaluate(eq(gd), eq(new Fixed(0)), any())).thenReturn(0);
            entry.recordStep(StepKind.MANIFEST, StepOutcome.ofObjects(List.of(UUID.randomUUID()), List.of()));

            handler.resolve(gd, entry, repeat);

            assertThat(entry.getEffectsToResolve()).hasSize(2);
            assertThat(entry.getResolutionResults().outcome(StepKind.MANIFEST).happened()).isFalse();
        }
    }

    @Nested
    @DisplayName("For each target")
    class ForEachTarget {

        @Test
        @DisplayName("Binds each target in turn order from the active player, then gives the entry its target back")
        void bindsEachTargetInTurnOrder() {
            RepeatEffect repeat = RepeatEffect.forEachTarget(DRAW);
            StackEntry entry = resolving(repeat);
            UUID otherPlayersPermanent = UUID.randomUUID();
            entry.chooseTargetIds(List.of(activeId, otherPlayersPermanent, otherId));
            entry.setTargetId(activeId);
            when(gameQueryService.findPermanentController(gd, otherPlayersPermanent)).thenReturn(otherId);

            handler.resolve(gd, entry, repeat);

            assertThat(entry.getEffectsToResolve()).containsExactly(repeat,
                    new RepeatEffect(new RepeatEffect.BoundTo(otherPlayersPermanent), DRAW),
                    new RepeatEffect(new RepeatEffect.BoundTo(otherId), DRAW),
                    new RepeatEffect(new RepeatEffect.BoundTo(activeId), DRAW),
                    new RepeatEffect(new RepeatEffect.BoundTo(activeId), null));
        }

        @Test
        @DisplayName("A bound repetition makes its target the entry's target and puts the effect next")
        void boundRepetitionSetsTheTarget() {
            UUID targetId = UUID.randomUUID();
            RepeatEffect bound = new RepeatEffect(new RepeatEffect.BoundTo(targetId), DRAW);
            StackEntry entry = resolving(bound);

            handler.resolve(gd, entry, bound);

            assertThat(entry.getTargetId()).isEqualTo(targetId);
            assertThat(entry.getEffectsToResolve()).containsExactly(bound, DRAW);
        }

        @Test
        @DisplayName("Every unbound step of a repetition, one spliced in later too, reads only that repetition's target")
        void unboundStepsReadTheRepetitionsTarget() {
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();
            RepeatEffect bound = new RepeatEffect(new RepeatEffect.BoundTo(first), DRAW);
            StackEntry entry = resolving(bound);
            entry.chooseTargetIds(List.of(first, second));
            CardEffect splicedLater = new DrawCardEffect(2);

            handler.resolve(gd, entry, bound);

            assertThat(entry.targetsForEffect(splicedLater)).containsExactly(first);
            assertThat(entry.targetsForBoundEffectGroup(splicedLater)).containsExactly(first);
        }

        @Test
        @DisplayName("The step that ends the loop unbinds the repetitions' target")
        void theEndUnbindsTheTarget() {
            UUID first = UUID.randomUUID();
            UUID second = UUID.randomUUID();
            RepeatEffect bound = new RepeatEffect(new RepeatEffect.BoundTo(first), DRAW);
            RepeatEffect end = new RepeatEffect(new RepeatEffect.BoundTo(first), null);
            StackEntry entry = resolving(bound);
            entry.chooseTargetIds(List.of(first, second));
            handler.resolve(gd, entry, bound);

            handler.resolve(gd, entry, end);

            assertThat(entry.targetsForEffect(DRAW)).containsExactly(first, second);
            assertThat(entry.targetsForBoundEffectGroup(DRAW)).isNull();
        }

        @Test
        @DisplayName("Does nothing with no legal target")
        void noTargetsDoNothing() {
            RepeatEffect repeat = RepeatEffect.forEachTarget(DRAW);
            StackEntry entry = resolving(repeat);

            handler.resolve(gd, entry, repeat);

            assertThat(entry.getEffectsToResolve()).containsExactly(repeat);
        }
    }

    @Nested
    @DisplayName("For each player")
    class ForEachPlayer {

        @Test
        @DisplayName("Puts one run for each player in turn order from the active player, then the loop's end")
        void insertsOneRunPerPlayerInTurnOrder() {
            RepeatEffect repeat = RepeatEffect.forEachPlayer(Subjects.eachPlayer(), DRAW);
            StackEntry entry = resolving(repeat);
            when(subjectResolutionService.players(gd, entry, repeat, Subjects.eachPlayer()))
                    .thenReturn(List.of(activeId, otherId));

            handler.resolve(gd, entry, repeat);

            assertThat(entry.getEffectsToResolve()).containsExactly(repeat,
                    new RepeatEffect(new RepeatEffect.ForPlayer(otherId), DRAW),
                    new RepeatEffect(new RepeatEffect.ForPlayer(activeId), DRAW),
                    new RepeatEffect(new RepeatEffect.ForEachPlayerEnds(), null));
        }

        @Test
        @DisplayName("Runs once for each player however often its subject names them")
        void eachPlayerRunsOnce() {
            RepeatEffect repeat = RepeatEffect.forEachPlayer(Subjects.eachPlayer(), DRAW);
            StackEntry entry = resolving(repeat);
            when(subjectResolutionService.players(gd, entry, repeat, Subjects.eachPlayer()))
                    .thenReturn(List.of(activeId, otherId, activeId));

            handler.resolve(gd, entry, repeat);

            assertThat(entry.getEffectsToResolve()).containsExactly(repeat,
                    new RepeatEffect(new RepeatEffect.ForPlayer(otherId), DRAW),
                    new RepeatEffect(new RepeatEffect.ForPlayer(activeId), DRAW),
                    new RepeatEffect(new RepeatEffect.ForEachPlayerEnds(), null));
        }

        @Test
        @DisplayName("Does nothing when it names no player")
        void noPlayersDoNothing() {
            RepeatEffect repeat = RepeatEffect.forEachPlayer(Subjects.eachOpponent(), DRAW);
            StackEntry entry = resolving(repeat);
            when(subjectResolutionService.players(gd, entry, repeat, Subjects.eachOpponent())).thenReturn(List.of());

            handler.resolve(gd, entry, repeat);

            assertThat(entry.getEffectsToResolve()).containsExactly(repeat);
        }

        @Test
        @DisplayName("Each run makes its player \"that player\" and reads only its own steps' results")
        void eachRunBindsItsPlayerAndBeginsFromTheStepsBeforeTheLoop() {
            UUID chosenBefore = UUID.randomUUID();
            UUID chosenByOther = UUID.randomUUID();
            RepeatEffect repeat = RepeatEffect.forEachPlayer(Subjects.eachPlayer(), DRAW);
            StackEntry entry = resolving(repeat);
            entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(chosenBefore), List.of()));
            when(subjectResolutionService.players(gd, entry, repeat, Subjects.eachPlayer()))
                    .thenReturn(List.of(activeId, otherId));
            handler.resolve(gd, entry, repeat);

            runAt(entry, 1);
            assertThat(entry.getTriggeringPlayerId()).isEqualTo(otherId);
            assertThat(entry.getEffectsToResolve().get(2)).isEqualTo(DRAW);
            entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(chosenByOther), List.of(otherId)));

            runAt(entry, 3);
            assertThat(entry.getTriggeringPlayerId()).isEqualTo(activeId);
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(chosenBefore);
        }

        @Test
        @DisplayName("After the last run the runs' results add up and \"that player\" is what it was before the loop")
        void theEndAddsTheRunsUpAndRestoresThePlayer() {
            UUID chosenByOther = UUID.randomUUID();
            UUID chosenByActive = UUID.randomUUID();
            UUID playerBefore = UUID.randomUUID();
            RepeatEffect repeat = RepeatEffect.forEachPlayer(Subjects.eachPlayer(), DRAW);
            StackEntry entry = resolving(repeat);
            entry.setTriggeringPlayerId(playerBefore);
            when(subjectResolutionService.players(gd, entry, repeat, Subjects.eachPlayer()))
                    .thenReturn(List.of(activeId, otherId));
            handler.resolve(gd, entry, repeat);

            runAt(entry, 1);
            entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(chosenByOther), List.of(otherId)));
            runAt(entry, 3);
            entry.recordStep(StepKind.CHOOSE, StepOutcome.ofObjects(List.of(chosenByActive), List.of(activeId)));
            runAt(entry, 5);

            assertThat(entry.getTriggeringPlayerId()).isEqualTo(playerBefore);
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE).objectIds())
                    .containsExactly(chosenByOther, chosenByActive);
        }

        @Test
        @DisplayName("A player who has left the game has no run")
        void aPlayerWhoLeftHasNoRun() {
            RepeatEffect run = new RepeatEffect(new RepeatEffect.ForPlayer(UUID.randomUUID()), DRAW);
            StackEntry entry = resolving(run);
            entry.beginPlayerRuns();

            handler.resolve(gd, entry, run);

            assertThat(entry.getEffectsToResolve()).containsExactly(run);
            assertThat(entry.getTriggeringPlayerId()).isNull();
        }

        private void runAt(StackEntry entry, int index) {
            entry.setResolvingEffectIndex(index);
            handler.resolve(gd, entry, entry.getEffectsToResolve().get(index));
        }
    }

    @Nested
    @DisplayName("Until no one does it")
    class UntilNoOne {

        @Test
        @DisplayName("Puts one repetition and the check after it, the step of its kind begun as nothing")
        void insertsOneRepetitionThenTheCheck() {
            RepeatEffect repeat = RepeatEffect.untilNoOne(StepKind.PAY_LIFE, DRAW);
            StackEntry entry = resolving(repeat);
            entry.recordStep(StepKind.PAY_LIFE, StepOutcome.ofAmounts(Map.of(activeId, 4)));

            handler.resolve(gd, entry, repeat);

            assertThat(entry.getEffectsToResolve()).containsExactly(repeat, DRAW,
                    new RepeatEffect(new RepeatEffect.UntilNoOneAgain(StepKind.PAY_LIFE, StepOutcome.NONE), DRAW));
            assertThat(entry.getResolutionResults().outcome(StepKind.PAY_LIFE).happened()).isFalse();
        }

        @Test
        @DisplayName("Repeats after a repetition whose step happened, and ends after one whose step didn't")
        void repeatsUntilARepetitionDoesNothing() {
            RepeatEffect repeat = RepeatEffect.untilNoOne(StepKind.PAY_LIFE, DRAW);
            StackEntry entry = resolving(repeat);
            handler.resolve(gd, entry, repeat);

            entry.recordStep(StepKind.PAY_LIFE, StepOutcome.ofAmounts(Map.of(activeId, 3, otherId, 0)));
            runAt(entry, 2);
            assertThat(entry.getEffectsToResolve()).hasSize(5);
            assertThat(entry.getEffectsToResolve().get(3)).isEqualTo(DRAW);
            assertThat(entry.getResolutionResults().outcome(StepKind.PAY_LIFE).happened()).isFalse();

            entry.recordStep(StepKind.PAY_LIFE, StepOutcome.ofAmounts(Map.of(activeId, 0, otherId, 2)));
            runAt(entry, 4);
            assertThat(entry.getEffectsToResolve()).hasSize(7);

            entry.recordStep(StepKind.PAY_LIFE, StepOutcome.ofAmounts(Map.of(activeId, 0, otherId, 0)));
            runAt(entry, 6);

            assertThat(entry.getEffectsToResolve()).hasSize(7);
            StepOutcome total = entry.getResolutionResults().outcome(StepKind.PAY_LIFE);
            assertThat(total.amount()).isEqualTo(5);
            assertThat(total.amountByPlayer()).containsEntry(activeId, 3).containsEntry(otherId, 2);
        }

        @Test
        @DisplayName("A first repetition that does nothing ends the loop with nothing done")
        void aFirstRepetitionThatDoesNothingEndsTheLoop() {
            RepeatEffect repeat = RepeatEffect.untilNoOne(StepKind.PAY_LIFE, DRAW);
            StackEntry entry = resolving(repeat);
            handler.resolve(gd, entry, repeat);

            entry.recordStep(StepKind.PAY_LIFE, StepOutcome.ofAmounts(Map.of(activeId, 0, otherId, 0)));
            runAt(entry, 2);

            assertThat(entry.getEffectsToResolve()).hasSize(3);
            assertThat(entry.getResolutionResults().outcome(StepKind.PAY_LIFE).happened()).isFalse();
        }

        private void runAt(StackEntry entry, int index) {
            entry.setResolvingEffectIndex(index);
            handler.resolve(gd, entry, entry.getEffectsToResolve().get(index));
        }
    }

    @Nested
    @DisplayName("You may repeat")
    class MayRepeat {

        @Test
        @DisplayName("Puts one repetition, then the question whether to repeat it")
        void insertsOneRepetitionThenTheQuestion() {
            RepeatEffect repeat = RepeatEffect.youMayRepeat(DRAW, "Again?");
            StackEntry entry = resolving(repeat);

            handler.resolve(gd, entry, repeat);

            assertThat(entry.getEffectsToResolve()).containsExactly(repeat, DRAW, new MayEffect(repeat, "Again?"));
        }

        @Test
        @DisplayName("\"That opponent may repeat this process\" asks the player named")
        void asksTheDecider() {
            RepeatEffect repeat = RepeatEffect.youMayRepeat(DRAW, "Again?").decidedBy(MayChoicePlayer.TARGET_PLAYER);
            StackEntry entry = resolving(repeat);

            handler.resolve(gd, entry, repeat);

            assertThat(entry.getEffectsToResolve()).containsExactly(repeat, DRAW,
                    new MayEffect(repeat, "Again?", null, MayChoicePlayer.TARGET_PLAYER));
        }

        @Test
        @DisplayName("Asks the question only while its condition holds")
        void asksOnlyWhileTheConditionHolds() {
            Condition condition = Conditions.cardsInHandAtLeast(1);
            RepeatEffect repeat = RepeatEffect.youMayRepeat(DRAW, "Again?", condition);
            StackEntry entry = resolving(repeat);

            handler.resolve(gd, entry, repeat);

            assertThat(entry.getEffectsToResolve()).containsExactly(repeat, DRAW,
                    new ConditionalEffect(condition, new MayEffect(repeat, "Again?")));
        }

        @Test
        @DisplayName("\"You may pay. If you do, repeat this process\" puts the payment after the repetition")
        void insertsThePaymentForARepetition() {
            RepeatEffect repeat = RepeatEffect.youMayPayToRepeat("{G}", DRAW);
            StackEntry entry = resolving(repeat);

            handler.resolve(gd, entry, repeat);

            assertThat(entry.getEffectsToResolve()).hasSize(3).startsWith(repeat, DRAW);
            assertThat(entry.getEffectsToResolve().getLast()).isInstanceOfSatisfying(UnlessPaysEffect.class, pay -> {
                assertThat(pay.ransom()).isEqualTo(new PayManaCost("{G}"));
                assertThat(pay.ifPaid()).isEqualTo(repeat);
                assertThat(pay.ifNotPaid()).isNull();
            });
        }
    }

    @Test
    @DisplayName("One time of a repeated \"unless\" takes those who paid for it as the accepted players, then does its effect")
    void oneTimeTakesItsPayersAsAccepted() {
        StackEntry entry = resolving(new RepeatEffect(new RepeatEffect.ForAccepted(List.of(otherId)), DRAW));
        entry.setAcceptedPlayerIds(List.of(activeId));

        handler.resolve(gd, entry, entry.getEffectsToResolve().getFirst());

        assertThat(entry.getAcceptedPlayerIds()).containsExactly(otherId);
        assertThat(entry.getEffectsToResolve().get(1)).isEqualTo(DRAW);
    }
}
