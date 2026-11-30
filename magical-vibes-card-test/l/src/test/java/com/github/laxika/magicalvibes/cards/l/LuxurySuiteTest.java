package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed(LuxurySuite.class)
class LuxurySuiteTest extends BaseCardTest {

    @Test
    @DisplayName("Enters tapped in a two-player game")
    void entersTappedInTwoPlayerGame() {
        playLuxurySuite();

        assertThat(findPermanent(player1, "Luxury Suite").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Enters untapped when its controller has two opponents")
    void entersUntappedWithTwoOpponents() {
        harness.addOpponent("Charlie");

        playLuxurySuite();

        assertThat(findPermanent(player1, "Luxury Suite").isTapped()).isFalse();
    }

    @Test
    @DisplayName("Tapping for black mana produces one black")
    void tappingForBlackProducesMana() {
        addReadyLuxurySuite();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
        assertThat(findPermanent(player1, "Luxury Suite").isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Tapping for red mana produces one red")
    void tappingForRedProducesMana() {
        addReadyLuxurySuite();

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(findPermanent(player1, "Luxury Suite").isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Enters tapped when put onto the battlefield in a two-player game")
    void entersTappedWhenPutOntoBattlefield() {
        Permanent permanent = harness.enterBattlefieldAndReturn(player1, new LuxurySuite());

        assertThat(permanent.isTapped()).isTrue();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Enters untapped when put onto the battlefield with two opponents")
    void entersUntappedWhenPutOntoBattlefieldWithTwoOpponents() {
        harness.addOpponent("Charlie");

        Permanent permanent = harness.enterBattlefieldAndReturn(player1, new LuxurySuite());

        assertThat(permanent.isTapped()).isFalse();
        assertThat(gd.stack).isEmpty();
    }

    private void playLuxurySuite() {
        harness.setHand(player1, List.of(new LuxurySuite()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.playLand(player1, 0);
    }

    private void addReadyLuxurySuite() {
        harness.addToBattlefield(player1, new LuxurySuite());
    }
}
