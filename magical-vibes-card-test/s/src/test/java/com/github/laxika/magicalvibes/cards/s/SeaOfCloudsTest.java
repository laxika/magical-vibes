package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({SeaOfClouds.class})
class SeaOfCloudsTest extends BaseCardTest {

    @Test
    @DisplayName("Enters tapped in a two-player game")
    void entersTappedInTwoPlayerGame() {
        playSeaOfClouds();

        assertThat(findPermanent(player1, "Sea of Clouds").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Enters untapped when its controller has two opponents")
    void entersUntappedWithTwoOpponents() {
        harness.addOpponent("Charlie");

        playSeaOfClouds();

        assertThat(findPermanent(player1, "Sea of Clouds").isTapped()).isFalse();
    }

    @Test
    @DisplayName("Tapping for white mana produces one white")
    void tappingForWhiteProducesMana() {
        addReadySeaOfClouds();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Tapping for blue mana produces one blue")
    void tappingForBlueProducesMana() {
        addReadySeaOfClouds();

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Enters tapped when put directly onto the battlefield with one opponent")
    void entersTappedWithoutBeingPlayed() {
        Permanent permanent = harness.enterBattlefieldAndReturn(player1, new SeaOfClouds());

        assertThat(permanent.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Enters untapped when put directly onto the battlefield with two opponents")
    void entersUntappedWithoutBeingPlayedWithTwoOpponents() {
        harness.addOpponent("Charlie");

        Permanent permanent = harness.enterBattlefieldAndReturn(player1, new SeaOfClouds());

        assertThat(permanent.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can produce mana immediately after entering untapped")
    void canProduceManaOnTheTurnItEnters() {
        harness.addOpponent("Charlie");
        playSeaOfClouds();

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(findPermanent(player1, "Sea of Clouds").isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    private void playSeaOfClouds() {
        harness.setHand(player1, List.of(new SeaOfClouds()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.playLand(player1, 0);
    }

    private Permanent addReadySeaOfClouds() {
        return addCreatureReady(player1, new SeaOfClouds());
    }
}
