package com.github.laxika.magicalvibes.ai.interaction;

import com.github.laxika.magicalvibes.model.CombatDamageTarget;
import com.github.laxika.magicalvibes.model.InteractionOptions;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The answers an AI falls back on once its own was refused")
class LastResortAnswersTest {

    private static List<InteractionAnswer> answersTo(InteractionOptions options) {
        PendingInteraction.XValueChoice asked = Mockito.mock(PendingInteraction.XValueChoice.class);
        Mockito.when(asked.legalOptions()).thenReturn(options);
        return LastResortAnswers.of(asked);
    }

    @Test
    @DisplayName("Declining a choice of a card comes before each card")
    void declinesFirst() {
        assertThat(answersTo(new InteractionOptions.CardIndexPick(List.of(1, 3), true))).containsExactly(
                new InteractionAnswer.CardIndexChosen(-1), new InteractionAnswer.CardIndexChosen(1),
                new InteractionAnswer.CardIndexChosen(3));
        assertThat(answersTo(new InteractionOptions.CardIndexPick(List.of(1), false)))
                .containsExactly(new InteractionAnswer.CardIndexChosen(1));
        assertThat(answersTo(InteractionOptions.ACCEPT_DECLINE)).containsExactly(
                new InteractionAnswer.MayAbilityChosen(false), new InteractionAnswer.MayAbilityChosen(true));
    }

    @Test
    @DisplayName("Selections come smallest first, none smaller than the prompt's minimum")
    void smallestSelectionsFirst() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        assertThat(answersTo(new InteractionOptions.MultiPermanentPick(List.of(a, b, c), 1, 2))).containsExactly(
                new InteractionAnswer.PermanentsChosen(List.of(a)), new InteractionAnswer.PermanentsChosen(List.of(b)),
                new InteractionAnswer.PermanentsChosen(List.of(c)),
                new InteractionAnswer.PermanentsChosen(List.of(a, b)),
                new InteractionAnswer.PermanentsChosen(List.of(b, c)));
        assertThat(answersTo(new InteractionOptions.MultiCardPick(List.of(a, b), 0, 1)).getFirst())
                .isEqualTo(new InteractionAnswer.CardsChosen(List.of()));
    }

    @Test
    @DisplayName("Numbers come least first, and a huge range is cut off")
    void leastNumbersFirst() {
        assertThat(answersTo(new InteractionOptions.NumberPick(2, 1_000_000)))
                .hasSizeLessThan(1000)
                .startsWith(IntStream.range(2, 5).mapToObj(InteractionAnswer.NumberChosen::new)
                        .toArray(InteractionAnswer[]::new));
    }

    @Test
    @DisplayName("A prompt whose answers aren't enumerated has none to fall back on")
    void nothingForUnenumeratedOptions() {
        assertThat(answersTo(InteractionOptions.UNENUMERATED)).isEmpty();
    }

    @Test
    @DisplayName("Combat damage goes all to one recipient, each in turn")
    void combatDamageToOneRecipient() {
        UUID blocker = UUID.randomUUID();
        UUID player = UUID.randomUUID();
        var asked = new PendingInteraction.CombatDamageAssignment(UUID.randomUUID(), 3, UUID.randomUUID(),
                GameText.plain("Attacker"), 5, List.of(new CombatDamageTarget(blocker, GameText.plain("Blocker"), 2, 0, false),
                new CombatDamageTarget(player, GameText.plain("Player"), 0, 0, true)), true, false, false);

        assertThat(LastResortAnswers.of(asked)).containsExactly(
                new InteractionAnswer.CombatDamageAssigned(3, Map.of(blocker, 5)),
                new InteractionAnswer.CombatDamageAssigned(3, Map.of(player, 5)));
    }
}
