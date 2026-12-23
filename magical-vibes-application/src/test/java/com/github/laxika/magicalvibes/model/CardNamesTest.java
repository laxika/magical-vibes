package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.HasAllCardNamesEffect;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CardNamesTest {

    private static final List<String> EVERY = List.of(CardNames.EVERY);

    @Test
    @DisplayName("A split card has each half's name, a card with all card names every name and a nameless card none")
    void namesOfACard() {
        assertThat(CardNames.of(card("Fire // Ice"))).containsExactly("Fire", "Ice");
        assertThat(CardNames.of(cardWithEveryName())).isEqualTo(EVERY);
        assertThat(CardNames.of(card(""))).isEmpty();
        assertThat(CardNames.of(null)).isEmpty();
    }

    @Test
    @DisplayName("Two objects have the same name when they have one in common, and objects without names never do")
    void sharing() {
        assertThat(CardNames.share(List.of("Fire", "Ice"), List.of("Ice"))).isTrue();
        assertThat(CardNames.share(List.of("Fire"), List.of("Ice"))).isFalse();
        assertThat(CardNames.share(List.of(), List.of())).isFalse();
        assertThat(CardNames.share(List.of(), EVERY)).isFalse();
    }

    @Test
    @DisplayName("Every card name is in common with any card's name but not with a token's")
    void everyNameIsInCommonWithCardsOnly() {
        assertThat(CardNames.share(EVERY, List.of("Forest"))).isTrue();
        assertThat(CardNames.share(EVERY, EVERY)).isTrue();
        assertThat(CardNames.share(EVERY, List.of("Zombie Token"))).isFalse();
        assertThat(cardWithEveryName().hasName("Forest")).isTrue();
        assertThat(card("Forest").hasName(CardNames.EVERY)).isTrue();
    }

    @Test
    @DisplayName("Objects have different names only when each has one and no two have one in common")
    void allDifferent() {
        assertThat(CardNames.allDifferent(List.of(List.of("Forest"), List.of("Island")))).isTrue();
        assertThat(CardNames.allDifferent(List.of(List.of("Forest"), List.of()))).isFalse();
        assertThat(CardNames.allDifferent(List.of(List.of("Forest"), EVERY))).isFalse();
    }

    @Test
    @DisplayName("The most objects with different names leaves out one with every name beside other cards")
    void mostDifferent() {
        assertThat(CardNames.mostDifferent(List.of(EVERY, List.of("Forest"), List.of("Island"), List.of("Forest"),
                List.of()))).isEqualTo(2);
        assertThat(CardNames.mostDifferent(List.of(EVERY, EVERY))).isEqualTo(1);
        assertThat(CardNames.mostDifferent(List.of(EVERY, List.of("Zombie Token")))).isEqualTo(2);
    }

    @Test
    @DisplayName("A card with every name completes a group with one name but doesn't unite two different names")
    void oneNameGroup() {
        List<List<String>> objects = List.of(EVERY, List.of("Forest"), List.of("Island"));
        assertThat(CardNames.oneNameGroup(2, List.of(), objects)).isTrue();
        assertThat(CardNames.oneNameGroup(3, List.of(), objects)).isFalse();
        assertThat(CardNames.oneNameGroup(2, List.of(List.of("Forest"), List.of("Island")), objects)).isFalse();
    }

    @Test
    @DisplayName("Library cards with every name can be found in place of any of the cards with different names")
    void differentInSearch() {
        List<Card> found = List.of(cardWithEveryName(), cardWithEveryName(), card("Forest"));
        assertThat(CardNames.differentInSearch(found, card -> true)).isTrue();
        assertThat(CardNames.differentInSearch(found, card -> false)).isFalse();
        assertThat(CardNames.mostDifferentInSearch(found, card -> true)).isEqualTo(3);
        assertThat(CardNames.mostDifferentInSearch(found, card -> false)).isEqualTo(1);
    }

    private static Card card(String name) {
        Card card = new Card();
        card.setName(name);
        return card;
    }

    private static Card cardWithEveryName() {
        Card card = card("Omnipresent Impostor");
        card.addStaticEffect(new HasAllCardNamesEffect());
        return card;
    }
}
