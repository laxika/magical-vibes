package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Unit tests for {@link CardPicks} and its place on a {@link StackEntry}. */
class CardPicksTest {

    private final UUID first = UUID.randomUUID();
    private final UUID second = UUID.randomUUID();
    private final GameData gd = new GameData(UUID.randomUUID(), "test", UUID.randomUUID(), "Player");

    private static StackEntry entry() {
        return new StackEntry(StackEntryType.ACTIVATED_ABILITY, new Card(), UUID.randomUUID(), "ability", List.of());
    }

    private void park(StackEntry entry, int index) {
        gd.pendingEffectResolutionEntry = entry;
        gd.pendingEffectResolutionIndex = index;
    }

    @Test
    @DisplayName("The effect takes its answer with its place and what it picked before, and the entry keeps none of it")
    void answerIsTakenOnce() {
        StackEntry entry = entry();
        entry.setProgress(CardPicks.asking(1, 2, List.of(first)));
        park(entry, 1);

        gd.answerCardPicks(List.of(second));

        assertThat(gd.openCardPicks()).isNull();
        assertThat(entry.takeCardPicks(1)).isEqualTo(new CardPicks(1, 2, List.of(first), List.of(second)));
        assertThat(entry.takeCardPicks(1)).isNull();
        assertThat(entry.cardPicks(1)).isNull();
    }

    @Test
    @DisplayName("An open question is no answer, and none of another effect of the entry")
    void openQuestionIsNotTaken() {
        StackEntry entry = entry();
        CardPicks asked = CardPicks.asking(1);
        entry.setProgress(asked);

        assertThat(entry.takeCardPicks(1)).isNull();
        assertThat(entry.takeCardPicks(0)).isNull();
        assertThat(entry.cardPicks(1)).isSameAs(asked);
        assertThat(entry.cardPicks(0)).isNull();
    }

    @Test
    @DisplayName("Choosing no card is an answer")
    void choosingNoneIsAnAnswer() {
        StackEntry entry = entry();
        entry.setProgress(CardPicks.asking(0));
        park(entry, 0);

        gd.answerCardPicks(List.of());

        assertThat(entry.takeCardPicks(0).answer()).isEmpty();
    }

    @Test
    @DisplayName("Nothing is answered where no parked effect waits for cards, and no answer twice")
    void refusesAnAnswerNobodyWaitsFor() {
        assertThatThrownBy(() -> gd.answerCardPicks(List.of(first))).isInstanceOf(IllegalStateException.class);

        StackEntry entry = entry();
        entry.setProgress(CardPicks.asking(0));
        park(entry, 0);
        gd.answerCardPicks(List.of(first));

        assertThatThrownBy(() -> gd.answerCardPicks(List.of(second))).isInstanceOf(IllegalStateException.class);
        assertThat(entry.cardPicks(0).answer()).containsExactly(first);
    }

    @Test
    @DisplayName("A choice in a resolution nested in another's leaves the outer one's question and picks as they are")
    void nestedResolutionHasItsOwn() {
        StackEntry outer = entry();
        StackEntry nested = entry();
        CardPicks outerPicks = CardPicks.asking(0, 1, List.of(first));
        outer.setProgress(outerPicks);
        nested.setProgress(CardPicks.asking(0));
        park(nested, 0);

        gd.answerCardPicks(List.of(second));
        assertThat(nested.takeCardPicks(0).answer()).containsExactly(second);
        park(outer, 0);

        assertThat(gd.openCardPicks()).isSameAs(outerPicks);
    }

    @Test
    @DisplayName("A resolution cut off in the middle of its choice leaves nothing for the next one")
    void cutOffResolutionLeavesNothing() {
        StackEntry cutOff = entry();
        cutOff.setProgress(CardPicks.asking(0));
        park(cutOff, 0);
        gd.answerCardPicks(List.of(first));

        StackEntry next = entry();
        park(next, 0);

        assertThat(gd.openCardPicks()).isNull();
        assertThat(next.takeCardPicks(0)).isNull();
    }

    @Test
    @DisplayName("An entry refuses to begin another effect's choice of cards while one is open")
    void openChoiceIsNeverOverwritten() {
        StackEntry entry = entry();
        entry.setProgress(CardPicks.asking(0));

        assertThatThrownBy(() -> entry.setProgress(CardPicks.asking(1))).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> entry.endProgress(1)).isInstanceOf(IllegalStateException.class);
        assertThat(entry.cardPicks(0)).isNotNull();
    }
}
