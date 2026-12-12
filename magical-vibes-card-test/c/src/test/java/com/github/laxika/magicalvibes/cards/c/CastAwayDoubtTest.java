package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({CastAwayDoubt.class})
class CastAwayDoubtTest extends BaseCardTest {

    @Test
    @DisplayName("Draws two cards and deals 2 damage to each player")
    void drawsTwoAndDamagesEachPlayer() {
        harness.castFromHand(player1, new CastAwayDoubt(), "{2}{B}");
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
        harness.assertInGraveyard(player1, "Cast Away Doubt");
    }
}
