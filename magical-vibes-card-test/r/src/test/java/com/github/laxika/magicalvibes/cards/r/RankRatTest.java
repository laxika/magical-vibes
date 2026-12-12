package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.b.BearCub;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

@CardUsed({RankRat.class, BearCub.class, Forest.class})
class RankRatTest extends BaseCardTest {

    @Test
    @DisplayName("When it enters, the opponent discards the card they choose")
    void opponentDiscardsChosenCard() {
        harness.setHand(player2, List.of(new Forest(), new BearCub()));

        castRankRat();
        harness.handleCardChosen(player2, 1);

        harness.assertOnBattlefield(player1, "Rank Rat");
        harness.assertInGraveyard(player2, "Bear Cub");
        harness.assertInHand(player2, "Forest");
    }

    @Test
    @DisplayName("The controller does not discard")
    void controllerKeepsHand() {
        harness.setHand(player2, List.of(new Forest()));

        harness.setHand(player1, List.of(new RankRat(), new BearCub()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
        harness.handleCardChosen(player2, 0);

        harness.assertInGraveyard(player2, "Forest");
        harness.assertInHand(player1, "Bear Cub");
    }

    @Test
    @DisplayName("An opponent with an empty hand discards nothing")
    void emptyOpposingHand() {
        harness.setHand(player2, List.of());

        castRankRat();

        harness.assertOnBattlefield(player1, "Rank Rat");
        harness.assertLife(player2, 20);
    }

    private void castRankRat() {
        harness.setHand(player1, List.of(new RankRat()));
        harness.addMana(player1, ManaColor.BLACK, 2);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
