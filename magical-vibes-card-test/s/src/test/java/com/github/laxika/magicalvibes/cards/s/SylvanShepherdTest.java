package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed(SylvanShepherd.class)
class SylvanShepherdTest extends BaseCardTest {

    @ParameterizedTest
    @ValueSource(ints = {1, 9})
    @DisplayName("A result from 1 through 9 gains 1 life")
    void lowResultGainsOneLife(int roll) {
        assertAttackGain(roll, 1);
    }

    @ParameterizedTest
    @ValueSource(ints = {10, 19})
    @DisplayName("A result from 10 through 19 gains 2 life")
    void middleResultGainsTwoLife(int roll) {
        assertAttackGain(roll, 2);
    }

    @Test
    @DisplayName("A result of 20 gains 5 life")
    void maximumResultGainsFiveLife() {
        assertAttackGain(20, 5);
    }

    @Test
    @DisplayName("Only the attacking Shepherd triggers")
    void nonattackingShepherdDoesNotTrigger() {
        addCreatureReady(player1, new SylvanShepherd());
        assertAttackGain(20, 5);
    }

    @Test
    @DisplayName("Each attacking Shepherd grants life independently")
    void multipleAttackingShepherdsEachTrigger() {
        harness.forceDieRolls(10, 10);
        harness.setLife(player1, 10);
        addCreatureReady(player1, new SylvanShepherd());
        addCreatureReady(player1, new SylvanShepherd());

        declareAttackers(List.of(0, 1));
        harness.passBothPriorities();
        harness.passBothPriorities();

        harness.assertLife(player1, 14);
    }

    @Test
    @DisplayName("An opponent's Shepherd grants life to that opponent")
    void opponentControlledShepherdGainsLifeForItsController() {
        harness.forceDieRolls(20);
        harness.setLife(player1, 10);
        harness.setLife(player2, 10);
        addCreatureReady(player2, new SylvanShepherd());
        addCreatureReady(player1, new SylvanShepherd());

        declareAttackers(player2, List.of(0));
        harness.passBothPriorities();

        harness.assertLife(player2, 15);
        harness.assertLife(player1, 10);
    }

    private void assertAttackGain(int roll, int lifeGain) {
        harness.forceDieRolls(roll);
        harness.setLife(player1, 10);
        addCreatureReady(player1, new SylvanShepherd());

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(10 + lifeGain);
    }
}
