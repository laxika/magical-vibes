package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GideonJura;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TheorixAnnex.class, GideonJura.class, GrizzlyBears.class})
class TheorixAnnexTest extends BaseCardTest {

    @Test
    @DisplayName("Enters tapped when you control no planeswalker")
    void entersTappedWithoutPlaneswalker() {
        harness.addToBattlefield(player1, new GrizzlyBears());

        Permanent annex = harness.enterBattlefieldAndReturn(player1, new TheorixAnnex());

        assertThat(annex.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Enters untapped when you control a planeswalker")
    void entersUntappedWithPlaneswalker() {
        harness.addToBattlefield(player1, new GideonJura());

        Permanent annex = harness.enterBattlefieldAndReturn(player1, new TheorixAnnex());

        assertThat(annex.isTapped()).isFalse();
    }

    @Test
    @DisplayName("An opponent's planeswalker does not let it enter untapped")
    void opponentPlaneswalkerDoesNotCount() {
        harness.addToBattlefield(player2, new GideonJura());

        Permanent annex = harness.enterBattlefieldAndReturn(player1, new TheorixAnnex());

        assertThat(annex.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Taps for blue mana")
    void tapsForBlue() {
        harness.addToBattlefield(player1, new TheorixAnnex());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }

    @Test
    @DisplayName("Taps for black mana")
    void tapsForBlack() {
        harness.addToBattlefield(player1, new TheorixAnnex());

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLACK)).isEqualTo(1);
    }
}
