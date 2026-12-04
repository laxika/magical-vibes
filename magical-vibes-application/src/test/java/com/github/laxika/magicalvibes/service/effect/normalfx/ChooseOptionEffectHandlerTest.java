package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.effect.ChooseOptionEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChooseOptionEffectHandlerTest {

    @Mock private SubjectResolutionService subjectResolutionService;
    @Mock private InteractionHandlerRegistry interactionHandlerRegistry;
    @Mock private GameLogService gameLogService;
    @Mock private GameQueryService gameQueryService;

    private ChooseOptionEffectHandler handler;
    private GameData gd;
    private UUID firstId;
    private UUID secondId;
    private UUID thirdId;
    private StackEntry entry;

    @BeforeEach
    void setUp() {
        handler = new ChooseOptionEffectHandler(subjectResolutionService, gameQueryService,
                interactionHandlerRegistry, gameLogService);
        firstId = UUID.randomUUID();
        secondId = UUID.randomUUID();
        thirdId = UUID.randomUUID();
        gd = new GameData(UUID.randomUUID(), "test", firstId, "Player1");
        for (UUID playerId : List.of(firstId, secondId, thirdId)) {
            gd.orderedPlayerIds.add(playerId);
            gd.playerIds.add(playerId);
            gd.playerIdToName.put(playerId, "P" + gd.playerIds.size());
        }
        entry = new StackEntry(StackEntryType.SORCERY_SPELL, new Card(), secondId, "Source", List.of());
        gd.pendingEffectResolutionEntry = entry;
    }

    @Test
    @DisplayName("Asks the choosers in APNAP order, changing nothing, then records who chose which option")
    void asksEachInApnapOrderThenRecords() {
        ChooseOptionEffect choose = ChooseOptionEffect.each(Subjects.eachPlayer(), "Fame", "Fortune");
        when(subjectResolutionService.players(gd, entry, choose, Subjects.eachPlayer()))
                .thenReturn(List.of(firstId, secondId));

        handler.resolve(gd, entry, choose);

        ChoiceContext.OptionChoice first = asked(firstId);
        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE_OPTION).happened()).isFalse();
        handler.completeChoice(gd, firstId, "Fortune", first);

        ChoiceContext.OptionChoice second = asked(secondId);
        assertThat(second.choices()).containsExactly(StepOutcome.Choice.ofOption(firstId, "Fortune"));
        handler.completeChoice(gd, secondId, "Fame", second);

        StepOutcome outcome = entry.getResolutionResults().outcome(StepKind.CHOOSE_OPTION);
        assertThat(outcome.amount()).isEqualTo(2);
        assertThat(outcome.choosersOf("Fame")).containsExactly(secondId);
        assertThat(outcome.choosersOf("Fortune")).containsExactly(firstId);
    }

    @Test
    @DisplayName("Starting with you, asks the controller first and then in turn order")
    void startingWithYouAsksTheControllerFirst() {
        ChooseOptionEffect choose = ChooseOptionEffect.each(Subjects.eachPlayer(), "Angel", "Demon")
                .startingWithYou();
        when(subjectResolutionService.players(gd, entry, choose, Subjects.eachPlayer()))
                .thenReturn(List.of(firstId, secondId, thirdId));

        handler.resolve(gd, entry, choose);
        ChoiceContext.OptionChoice context = asked(secondId);

        assertThat(context.remainingChooserIds()).containsExactly(thirdId, firstId);
    }

    @Test
    @DisplayName("Skips a chooser who has left the game, and records an empty choice when nobody is left")
    void skipsPlayersWhoLeft() {
        ChooseOptionEffect choose = ChooseOptionEffect.each(Subjects.eachOpponent(), "Fame", "Fortune");
        when(subjectResolutionService.players(gd, entry, choose, Subjects.eachOpponent()))
                .thenReturn(List.of(thirdId));
        gd.playerIds.remove(thirdId);

        handler.resolve(gd, entry, choose);

        verify(interactionHandlerRegistry, never()).begin(eq(gd), any());
        assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE_OPTION).happened()).isFalse();
    }

    @Test
    @DisplayName("Rejects an answer that is not one of the options")
    void rejectsAnUnofferedOption() {
        ChoiceContext.OptionChoice context = new ChoiceContext.OptionChoice(List.of(), List.of(),
                List.of("Fame", "Fortune"), "Source");

        assertThatThrownBy(() -> handler.completeChoice(gd, firstId, "Glory", context))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Nested
    @DisplayName("A choice of a kind of counter on permanents")
    class CounterKind {

        private final ChooseOptionEffect choose = ChooseOptionEffect.counterKindOn(Subjects.permanentsYouControl());

        private void permanents(Permanent... permanents) {
            when(subjectResolutionService.players(gd, entry, choose, Subjects.you())).thenReturn(List.of(secondId));
            when(subjectResolutionService.permanents(gd, entry, choose, Subjects.permanentsYouControl()))
                    .thenReturn(List.of(permanents));
        }

        private Permanent withCounters(CounterType... kinds) {
            Permanent permanent = new Permanent(new Card());
            for (CounterType kind : kinds) {
                permanent.setCounterCount(kind, 1);
            }
            return permanent;
        }

        @Test
        @DisplayName("Offers each kind on the permanents once and records the kind chosen")
        void offersTheKindsOnThePermanentsAndRecordsTheChosenOne() {
            permanents(withCounters(CounterType.PLUS_ONE_PLUS_ONE, CounterType.SHIELD),
                    withCounters(CounterType.SHIELD));

            handler.resolve(gd, entry, choose);

            ChoiceContext.OptionChoice context = asked(secondId);
            assertThat(context.options()).containsExactlyInAnyOrder("+1/+1 counters", "shield counters");
            handler.completeChoice(gd, secondId, "shield counters", context);

            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE_OPTION).choosersOf("shield counters"))
                    .containsExactly(secondId);
            assertThat(entry.chosenCounterKind()).contains(CounterType.SHIELD);
        }

        @Test
        @DisplayName("A lone kind is chosen unasked")
        void takesALoneKindUnasked() {
            permanents(withCounters(CounterType.CHARGE), withCounters(CounterType.CHARGE));

            handler.resolve(gd, entry, choose);

            verify(interactionHandlerRegistry, never()).begin(eq(gd), any());
            assertThat(entry.chosenCounterKind()).contains(CounterType.CHARGE);
        }

        @Test
        @DisplayName("With no counters nothing is asked or chosen")
        void choosesNothingWithoutCounters() {
            permanents(withCounters());

            handler.resolve(gd, entry, choose);

            verify(interactionHandlerRegistry, never()).begin(eq(gd), any());
            assertThat(entry.getResolutionResults().outcome(StepKind.CHOOSE_OPTION).happened()).isFalse();
            assertThat(entry.chosenCounterKind()).isEmpty();
        }

        @Test
        @DisplayName("The counters of a permanent that can't be chosen aren't offered")
        void skipsAPermanentThatCantBeChosen() {
            Permanent unchoosable = withCounters(CounterType.SHIELD);
            permanents(unchoosable, withCounters(CounterType.CHARGE));
            when(gameQueryService.cantBeChosen(gd, unchoosable)).thenReturn(true);

            handler.resolve(gd, entry, choose);

            verify(interactionHandlerRegistry, never()).begin(eq(gd), any());
            assertThat(entry.chosenCounterKind()).contains(CounterType.CHARGE);
        }
    }

    private ChoiceContext.OptionChoice asked(UUID chooserId) {
        ArgumentCaptor<PendingInteraction> captor = ArgumentCaptor.forClass(PendingInteraction.class);
        verify(interactionHandlerRegistry, atLeastOnce()).begin(eq(gd), captor.capture());
        PendingInteraction.ColorChoice prompt = (PendingInteraction.ColorChoice) captor.getValue();
        assertThat(prompt.playerId()).isEqualTo(chooserId);
        return (ChoiceContext.OptionChoice) prompt.context();
    }
}
