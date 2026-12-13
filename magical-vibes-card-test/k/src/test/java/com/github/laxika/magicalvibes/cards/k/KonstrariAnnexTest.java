package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.a.AjaniGoldmane;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KonstrariAnnex.class, AjaniGoldmane.class, Plains.class})
class KonstrariAnnexTest extends BaseCardTest {

    @Test
    @DisplayName("Enters tapped when you control no planeswalker")
    void entersTappedWithoutPlaneswalker() {
        harness.addToBattlefield(player1, new Plains());
        harness.setHand(player1, List.of(new KonstrariAnnex()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.playLand(player1, 0);

        assertThat(findPermanent(player1, "Konstrari Annex").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Enters untapped when you control a planeswalker")
    void entersUntappedWithPlaneswalker() {
        harness.addToBattlefield(player1, new AjaniGoldmane());
        harness.setHand(player1, List.of(new KonstrariAnnex()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.playLand(player1, 0);

        assertThat(findPermanent(player1, "Konstrari Annex").isTapped()).isFalse();
    }

    @Test
    @DisplayName("An opponent's planeswalker does not let it enter untapped")
    void opponentPlaneswalkerDoesNotCount() {
        harness.addToBattlefield(player2, new AjaniGoldmane());

        Permanent annex = harness.enterBattlefieldAndReturn(player1, new KonstrariAnnex());

        assertThat(annex.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Taps for red or green mana")
    void tapsForRedOrGreen() {
        harness.addToBattlefield(player1, new KonstrariAnnex());
        harness.addToBattlefield(player1, new KonstrariAnnex());

        harness.activateAbility(player1, 0, 0, null, null);
        harness.activateAbility(player1, 1, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }
}
