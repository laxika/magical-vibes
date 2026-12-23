package com.github.laxika.magicalvibes.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("The mana cost of a card with two halves")
class GameDataManaCostTest {

    private GameData gd;

    @BeforeEach
    void setUp() {
        gd = new GameData(UUID.randomUUID(), "test", UUID.randomUUID(), "Player1");
    }

    @Test
    @DisplayName("A split card off the stack has the mana costs of both halves")
    void wholeSplitCardHasBothCosts() {
        ManaCost cost = gd.combinedManaCostOf(splitCard());

        assertThat(cost.countColorSymbols(ManaColor.BLACK)).isEqualTo(3);
        assertThat(cost.getManaValue()).isEqualTo(8);
    }

    @Test
    @DisplayName("A split card with one half's characteristics has only that half's mana cost")
    void halfHasItsOwnCost() {
        Card half = splitCard();
        half.applySplitHalf(half.getSplitHalves().get(1));

        assertThat(gd.combinedManaCostOf(half).countColorSymbols(ManaColor.BLACK)).isEqualTo(2);
    }

    @Test
    @DisplayName("A Room permanent has the mana costs of its unlocked doors, and none while both are locked")
    void roomPermanentHasUnlockedDoorCosts() {
        Card room = splitCard();
        room.setRoomDoorManaCosts(List.of("{2}{B}", "{3}{B}{B}"));
        Permanent permanent = new Permanent(room);
        assertThat(gd.manaCostOf(permanent)).isNull();

        permanent.unlockRoomDoor(0);
        assertThat(gd.manaCostOf(permanent).getManaValue()).isEqualTo(3);

        permanent.unlockRoomDoor(1);
        assertThat(gd.manaCostOf(permanent).getManaValue()).isEqualTo(8);
    }

    @Test
    @DisplayName("A miracle cost reduced from a split card's mana cost is each half's own")
    void reducedMiracleCostIsEachHalfsOwn() {
        assertThat(MiracleCost.reducedManaCostOf(gd, splitCard(), 4).halfCosts())
                .containsExactly("{B}", "{B}{B}");
    }

    private static Card splitCard() {
        Card card = new Card();
        card.setName("Left // Right");
        card.setType(CardType.ENCHANTMENT);
        card.setManaCost("{2}{B}");
        card.setSplitHalves(List.of(half("Left", "{2}{B}"), half("Right", "{3}{B}{B}")));
        return card;
    }

    private static OracleData half(String name, String manaCost) {
        return new OracleData(name, CardType.ENCHANTMENT, Set.of(), manaCost, CardColor.BLACK,
                List.of(CardColor.BLACK), List.of(CardColor.BLACK), Set.of(), List.of(), "", null, null, Set.of(),
                null, null, null);
    }
}
