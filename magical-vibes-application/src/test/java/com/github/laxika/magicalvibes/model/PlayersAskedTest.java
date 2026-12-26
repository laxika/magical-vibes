package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Unit tests for {@link PlayersAsked} and its place on a {@link StackEntry}. */
class PlayersAskedTest {

    private final UUID first = UUID.randomUUID();
    private final UUID second = UUID.randomUUID();
    private final UUID third = UUID.randomUUID();
    private final PlayersAsked asked = PlayersAsked.asking(1, List.of(first, second, third));
    private final PlayersAsked.Cards firstAnswer = new PlayersAsked.Cards(first, List.of(UUID.randomUUID()));

    private static StackEntry entry() {
        return new StackEntry(StackEntryType.ACTIVATED_ABILITY, new Card(), UUID.randomUUID(), "trigger", List.of());
    }

    @Test
    @DisplayName("An answer is added after the earlier ones and the next player is asked, the state before unchanged")
    void answersGoRoundInOrder() {
        PlayersAsked.Permanents secondAnswer = new PlayersAsked.Permanents(second, List.of(UUID.randomUUID()));

        PlayersAsked after = asked.answered(firstAnswer).answered(secondAnswer);

        assertThat(after.current()).isEqualTo(third);
        assertThat(after.answers()).containsExactly(firstAnswer, secondAnswer);
        assertThat(after.answers(PlayersAsked.Permanents.class)).containsExactly(secondAnswer);
        assertThat(asked.current()).isEqualTo(first);
        assertThat(asked.answers()).isEmpty();
    }

    @Test
    @DisplayName("Only the player being asked can answer")
    void refusesAnotherPlayersAnswer() {
        PlayersAsked.Cards early = new PlayersAsked.Cards(second, List.of());

        assertThatThrownBy(() -> asked.answered(early)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("A player with nothing to answer is skipped, and nobody is asked once all are done")
    void skippedPlayersLeaveNoAnswer() {
        PlayersAsked done = asked.skipped().skipped().skipped();

        assertThat(done.current()).isNull();
        assertThat(done.answers()).isEmpty();
    }

    @Test
    @DisplayName("A player who left the game is asked no more and their answer is dropped")
    void dropsPlayersWhoLeft() {
        PlayersAsked after = asked.answered(firstAnswer).among(List.of(third));

        assertThat(after.remaining()).containsExactly(third);
        assertThat(after.answers()).isEmpty();
        assertThat(asked.among(List.of(third, second, first))).isSameAs(asked);
    }

    @Test
    @DisplayName("An answer that can't be carried out is taken back and its player asked again before the others")
    void asksTheLastPlayerAgain() {
        PlayersAsked.Number secondAnswer = new PlayersAsked.Number(second, 3);

        PlayersAsked after = asked.answered(firstAnswer).answered(secondAnswer).again();

        assertThat(after.remaining()).containsExactly(second, third);
        assertThat(after.answers()).containsExactly(firstAnswer);
    }

    @Test
    @DisplayName("Answers carried out are gone, and the players left are still asked")
    void carriedOutAnswersAreGone() {
        PlayersAsked after = asked.answered(new PlayersAsked.Number(first, 2)).carriedOut();

        assertThat(after.answers()).isEmpty();
        assertThat(after.remaining()).containsExactly(second, third);
    }

    @Test
    @DisplayName("Only the effect at its own place in the entry finds it")
    void readByTheEffectsIndex() {
        StackEntry entry = entry();
        entry.setProgress(asked);

        assertThat(entry.playersAsked(1)).isSameAs(asked);
        assertThat(entry.playersAsked(0)).isNull();
        assertThat(entry.playersAsked(2)).isNull();
    }

    @Test
    @DisplayName("An answer is kept only for the effect that asks and from the player it asks")
    void entryKeepsOnlyTheAnswerAskedFor() {
        StackEntry entry = entry();
        entry.setProgress(asked);

        assertThat(entry.answerPlayersAsked(0, firstAnswer)).isFalse();
        assertThat(entry.answerPlayersAsked(1, new PlayersAsked.Cards(second, List.of()))).isFalse();
        assertThat(entry.playersAsked(1)).isSameAs(asked);

        assertThat(entry.answerPlayersAsked(1, firstAnswer)).isTrue();
        assertThat(entry.answerPlayersAsked(1, firstAnswer)).isFalse();
        assertThat(entry.playersAsked(1).answers()).containsExactly(firstAnswer);
    }

    @Test
    @DisplayName("A nested resolution's own entry asks without touching the outer one's players")
    void nestedResolutionHasItsOwn() {
        StackEntry outer = entry();
        StackEntry nested = entry();
        outer.setProgress(asked);
        nested.setProgress(PlayersAsked.asking(1, List.of(second)));

        assertThat(nested.answerPlayersAsked(1, new PlayersAsked.Cards(second, List.of()))).isTrue();

        assertThat(outer.playersAsked(1)).isSameAs(asked);
    }

    @Test
    @DisplayName("An entry refuses to begin the choices of another effect or kind while some are open")
    void openChoicesAreNeverOverwritten() {
        StackEntry entry = entry();
        UnlessAnswer payment = UnlessAnswer.asking(1, List.of(first, second));
        entry.setProgress(payment);

        assertThatThrownBy(() -> entry.setProgress(asked)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> entry.setProgress(UnlessAnswer.asking(2, List.of(first))))
                .isInstanceOf(IllegalStateException.class);
        assertThat(entry.unlessAnswer(1)).isSameAs(payment);

        entry.setProgress(payment.answered(true));
        assertThat(entry.unlessAnswer(1).anyPaid()).isTrue();

        entry.endProgress(1);
        entry.setProgress(asked);
        assertThatThrownBy(() -> entry.setProgress(PlayersAsked.asking(0, List.of(first))))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> entry.setProgress(payment)).isInstanceOf(IllegalStateException.class);
        assertThat(entry.playersAsked(1)).isSameAs(asked);
    }

    @Test
    @DisplayName("Only the effect whose choices are open can end them")
    void onlyItsOwnEffectEndsTheChoices() {
        StackEntry entry = entry();
        entry.endProgress(0);
        entry.setProgress(asked);

        assertThatThrownBy(() -> entry.endProgress(0)).isInstanceOf(IllegalStateException.class);
        assertThat(entry.playersAsked(1)).isSameAs(asked);

        entry.endProgress(1);
        assertThat(entry.playersAsked(1)).isNull();
    }
}
