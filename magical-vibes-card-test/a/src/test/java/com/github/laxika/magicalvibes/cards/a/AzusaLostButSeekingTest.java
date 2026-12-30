package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.Exploration;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.t.TurnToFrog;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AzusaLostButSeeking.class, Forest.class})
class AzusaLostButSeekingTest extends BaseCardTest {

    @Test
    @DisplayName("Controller may play two additional lands each turn; opponents may not")
    void grantsControllerOnlyTwoExtraLandPlays() {
        harness.addToBattlefield(player1, new AzusaLostButSeeking());

        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(3);
        assertThat(gqs.getMaxLandsThisTurn(gd, player2.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("The controller can actually play three lands in one turn")
    void controllerPlaysThreeLandsInOneTurn() {
        harness.addToBattlefield(player1, new AzusaLostButSeeking());
        harness.setHand(player1, List.of(new Forest(), new Forest(), new Forest()));

        harness.playLand(player1, 0);
        harness.playLand(player1, 0);
        harness.playLand(player1, 0);

        assertThat(countPermanents(player1, "Forest")).isEqualTo(3);
    }

    @Test
    @DisplayName("A fourth land play is refused")
    void fourthLandPlayIsRefused() {
        harness.addToBattlefield(player1, new AzusaLostButSeeking());
        harness.setHand(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));

        harness.playLand(player1, 0);
        harness.playLand(player1, 0);
        harness.playLand(player1, 0);

        assertThatThrownBy(() -> harness.playLand(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");

        assertThat(countPermanents(player1, "Forest")).isEqualTo(3);
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("Without Azusa on the battlefield the limit returns to one land")
    void limitReturnsToOneWhenAzusaLeaves() {
        harness.addToBattlefield(player1, new AzusaLostButSeeking());
        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(3);

        gd.playerBattlefields.get(player1.getId()).clear();

        assertThat(gqs.getMaxLandsThisTurn(gd, player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Azusa entering after the normal land play permits two more lands")
    void enteringAfterFirstLandGrantsTwoMorePlays() {
        harness.setHand(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));
        harness.playLand(player1, 0);
        harness.addToBattlefield(player1, new AzusaLostButSeeking());

        harness.playLand(player1, 0);
        harness.playLand(player1, 0);

        assertThatThrownBy(() -> harness.playLand(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
        assertThat(countPermanents(player1, "Forest")).isEqualTo(3);
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("Azusa leaving and returning does not reset lands already played")
    void leavingAndReturningDoesNotResetLandPlays() {
        var azusa = harness.addToBattlefieldAndReturn(player1, new AzusaLostButSeeking());
        harness.setHand(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest()));
        harness.playLand(player1, 0);
        harness.playLand(player1, 0);

        gd.playerBattlefields.get(player1.getId()).remove(azusa);

        assertThatThrownBy(() -> harness.playLand(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");

        harness.addToBattlefield(player1, new AzusaLostButSeeking());
        harness.playLand(player1, 0);

        assertThatThrownBy(() -> harness.playLand(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
        assertThat(countPermanents(player1, "Forest")).isEqualTo(3);
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @CardUsed({Exploration.class})
    @DisplayName("Azusa's additional land plays add to another card's additional land play")
    void isCumulativeWithOtherAdditionalLandPlays() {
        harness.addToBattlefield(player1, new AzusaLostButSeeking());
        harness.addToBattlefield(player1, new Exploration());
        harness.setHand(player1, List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest()));

        for (int i = 0; i < 4; i++) {
            harness.playLand(player1, 0);
        }

        assertThatThrownBy(() -> harness.playLand(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
        assertThat(countPermanents(player1, "Forest")).isEqualTo(4);
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @CardUsed({TurnToFrog.class})
    @DisplayName("Azusa grants no additional land plays after losing all abilities")
    void losingAllAbilitiesRemovesAdditionalLandPlays() {
        var azusa = harness.addToBattlefieldAndReturn(player1, new AzusaLostButSeeking());
        harness.setHand(player1, List.of(new TurnToFrog()));
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.castAndResolveInstant(player1, 0, azusa.getId());
        harness.setHand(player1, List.of(new Forest(), new Forest()));

        harness.playLand(player1, 0);

        assertThatThrownBy(() -> harness.playLand(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
        assertThat(countPermanents(player1, "Forest")).isEqualTo(1);
        harness.assertInHand(player1, "Forest");
    }

    @Test
    @DisplayName("Azusa does not permit land plays during an opponent's turn")
    void cannotPlayLandDuringOpponentsTurn() {
        harness.addToBattlefield(player1, new AzusaLostButSeeking());
        harness.setHand(player1, List.of(new Forest()));
        harness.forceActivePlayer(player2);

        assertThatThrownBy(() -> harness.playLand(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("not playable");
        assertThat(countPermanents(player1, "Forest")).isZero();
        harness.assertInHand(player1, "Forest");
    }
}
