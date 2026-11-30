package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed(BountifulPromenade.class)
class BountifulPromenadeTest extends BaseCardTest {

    @Test
    @DisplayName("Enters tapped in a two-player game")
    void entersTappedInTwoPlayerGame() {
        playBountifulPromenade();

        assertThat(findPermanent(player1, "Bountiful Promenade").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Enters untapped when its controller has two opponents")
    void entersUntappedWithTwoOpponents() {
        harness.addOpponent("Charlie");

        playBountifulPromenade();

        assertThat(findPermanent(player1, "Bountiful Promenade").isTapped()).isFalse();
    }

    @Test
    @DisplayName("Enters tapped even when put onto the battlefield without a land play")
    void entersTappedWithoutLandPlay() {
        Permanent permanent = harness.enterBattlefieldAndReturn(player1, new BountifulPromenade());

        assertThat(permanent.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Enters untapped without a land play when its controller has two opponents")
    void entersUntappedWithoutLandPlayWithTwoOpponents() {
        harness.addOpponent("Charlie");

        Permanent permanent = harness.enterBattlefieldAndReturn(player1, new BountifulPromenade());

        assertThat(permanent.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Can produce mana immediately after entering untapped")
    void producesManaOnTurnItEnters() {
        harness.addOpponent("Charlie");
        playBountifulPromenade();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(findPermanent(player1, "Bountiful Promenade").isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isZero();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Tapping for green mana produces one green")
    void tappingForGreenProducesMana() {
        addReadyBountifulPromenade();

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Tapping for white mana produces one white")
    void tappingForWhiteProducesMana() {
        addReadyBountifulPromenade();

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.WHITE)).isEqualTo(1);
    }

    private void playBountifulPromenade() {
        harness.setHand(player1, List.of(new BountifulPromenade()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.playLand(player1, 0);
    }

    private Permanent addReadyBountifulPromenade() {
        Permanent permanent = harness.addToBattlefieldAndReturn(player1, new BountifulPromenade());
        permanent.setSummoningSick(false);
        return permanent;
    }
}
