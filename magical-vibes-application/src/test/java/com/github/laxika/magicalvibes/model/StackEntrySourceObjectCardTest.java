package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class StackEntrySourceObjectCardTest {

    @Test
    @DisplayName("The source object of an ability of a copy is the copy's physical card, not the card it showed")
    void copyIsItsPhysicalCard() {
        Card physical = new Card();
        Card shown = new Card();
        Permanent copy = new Permanent(physical);
        copy.setCard(shown);
        StackEntry entry = ability(shown);
        entry.setSourcePermanentSnapshot(copy);

        assertThat(entry.getSourceObjectCard()).isSameAs(physical);
        assertThat(entry.getSourceObjectCardId()).isEqualTo(physical.getId());
    }

    @Test
    @DisplayName("The source object of an entry with no source permanent is its own card")
    void entryWithoutPermanentIsItsCard() {
        Card card = new Card();

        assertThat(ability(card).getSourceObjectCard()).isSameAs(card);
    }

    private static StackEntry ability(Card card) {
        return new StackEntry(StackEntryType.ACTIVATED_ABILITY, card, UUID.randomUUID(), "ability", List.of());
    }
}
