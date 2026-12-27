package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DivisionAskedTest {

    private final UUID divider = UUID.randomUUID();
    private final UUID first = UUID.randomUUID();
    private final UUID second = UUID.randomUUID();
    private final StackEntry entry = new StackEntry(StackEntryType.ACTIVATED_ABILITY, new Card(), divider, "ability",
            List.of());

    @Test
    @DisplayName("The divider's number is the share of the object asked about, kept after the earlier shares")
    void answerIsTheShareAskedFor() {
        entry.setProgress(new DivisionAsked(2, divider, second, Map.of(first, 1)));

        assertThat(entry.answerNumber(2, divider, 3)).isTrue();

        assertThat(entry.divisionAsked(2).recipientId()).isNull();
        assertThat(entry.takeDivision(2)).isEqualTo(Map.of(first, 1, second, 3));
        assertThat(entry.divisionAsked(2)).isNull();
    }

    @Test
    @DisplayName("A number of another player, or for another effect of the entry, is no share")
    void othersNumbersAreNoShare() {
        entry.setProgress(new DivisionAsked(2, divider, first, Map.of()));

        assertThat(entry.answerNumber(2, UUID.randomUUID(), 3)).isFalse();
        assertThat(entry.answerNumber(1, divider, 3)).isFalse();
        assertThat(entry.takeDivision(1)).isEmpty();
        assertThat(entry.takeDivision(2)).isEmpty();
    }

    @Test
    @DisplayName("Without a division a number answers the effect that asks its players one after another")
    void answersThePlayersAsked() {
        entry.setProgress(PlayersAsked.asking(0, List.of(divider)));

        assertThat(entry.answerNumber(0, divider, 4)).isTrue();

        assertThat(entry.playersAsked(0).answers()).containsExactly(new PlayersAsked.Number(divider, 4));
    }

    @Test
    @DisplayName("A share answered in a copy of the entry leaves the original asking")
    void copiesAreIndependent() {
        entry.setProgress(new DivisionAsked(0, divider, first, Map.of()));
        StackEntry copy = new StackEntry(entry);

        copy.answerNumber(0, divider, 2);

        assertThat(entry.divisionAsked(0).recipientId()).isEqualTo(first);
        assertThat(copy.divisionAsked(0).shares()).containsExactly(Map.entry(first, 2));
    }

    @Test
    @DisplayName("Nothing can be answered when no share is being asked")
    void refusesAnAnswerToNoQuestion() {
        var answered = new DivisionAsked(0, divider, first, Map.of()).answered(1);

        assertThatThrownBy(() -> answered.answered(1)).isInstanceOf(IllegalStateException.class);
    }
}
