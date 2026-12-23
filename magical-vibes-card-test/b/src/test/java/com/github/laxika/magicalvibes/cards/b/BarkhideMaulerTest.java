package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({BarkhideMauler.class, Forest.class})
class BarkhideMaulerTest extends BaseCardTest {

    @Test
    @DisplayName("Cycling can't be activated with only one mana")
    void cyclingRequiresTwoGenericMana() {
        harness.setHand(player1, List.of(new BarkhideMauler()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        assertThatThrownBy(() -> harness.activateHandAbility(player1, 0, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(gd.stack).isEmpty();
        harness.assertInHand(player1, "Barkhide Mauler");
    }

    @Test
    @DisplayName("Cycling discards the card and draws a card")
    void cyclingDiscardsTheCardAndDrawsOne() {
        harness.setHand(player1, List.of(new BarkhideMauler()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Barkhide Mauler");
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("Cycling discards the card as a cost and draws only when the ability resolves")
    void cyclingDiscardsAsACostAndDrawsOnlyOnResolution() {
        harness.setHand(player1, List.of(new BarkhideMauler()));
        harness.setLibrary(player1, List.of(new Forest(), new BarkhideMauler()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);

        harness.assertNotInHand(player1, "Barkhide Mauler");
        harness.assertInGraveyard(player1, "Barkhide Mauler");
        harness.assertNotInHand(player1, "Forest");
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);

        harness.passBothPriorities();

        harness.assertInHand(player1, "Forest");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cycling's generic cost can be paid with colored mana")
    void cyclingGenericCostCanBePaidWithColoredMana() {
        harness.setHand(player1, List.of(new BarkhideMauler()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Barkhide Mauler");
        harness.assertInHand(player1, "Forest");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cycling can be activated during an opponent's turn")
    void cyclingOnOpponentsTurn() {
        harness.setHand(player1, List.of(new BarkhideMauler()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.UPKEEP);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "Barkhide Mauler");
        harness.assertInHand(player1, "Forest");
        assertThat(gd.stack).isEmpty();
    }
}
