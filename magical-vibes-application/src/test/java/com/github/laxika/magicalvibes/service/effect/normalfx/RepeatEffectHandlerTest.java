package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.CardsInHandMatchingAtLeast;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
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

    private RepeatEffectHandler handler;
    private GameData gd;
    private UUID activeId;
    private UUID otherId;

    @BeforeEach
    void setUp() {
        handler = new RepeatEffectHandler(amountEvaluationService, gameQueryService);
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
        @DisplayName("Does nothing with no legal target")
        void noTargetsDoNothing() {
            RepeatEffect repeat = RepeatEffect.forEachTarget(DRAW);
            StackEntry entry = resolving(repeat);

            handler.resolve(gd, entry, repeat);

            assertThat(entry.getEffectsToResolve()).containsExactly(repeat);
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
        @DisplayName("Asks the question only while its condition holds")
        void asksOnlyWhileTheConditionHolds() {
            CardsInHandMatchingAtLeast condition = new CardsInHandMatchingAtLeast(1, null);
            RepeatEffect repeat = RepeatEffect.youMayRepeat(DRAW, "Again?", condition);
            StackEntry entry = resolving(repeat);

            handler.resolve(gd, entry, repeat);

            assertThat(entry.getEffectsToResolve()).containsExactly(repeat, DRAW,
                    new ConditionalEffect(condition, new MayEffect(repeat, "Again?")));
        }
    }
}
