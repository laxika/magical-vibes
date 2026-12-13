package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.a.AjaniGoldmane;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TransformativeCommons.class, AjaniGoldmane.class})
class TransformativeCommonsTest extends BaseCardTest {

    @Test
    @DisplayName("Enters tapped when you control no planeswalker")
    void entersTappedWithoutPlaneswalker() {
        harness.setHand(player1, List.of(new TransformativeCommons()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.playLand(player1, 0);

        assertThat(findPermanent(player1, "Transformative Commons").isTapped()).isTrue();
    }

    @Test
    @DisplayName("Enters untapped when you control a planeswalker")
    void entersUntappedWithPlaneswalker() {
        harness.addToBattlefield(player1, new AjaniGoldmane());
        harness.setHand(player1, List.of(new TransformativeCommons()));
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);

        harness.playLand(player1, 0);

        assertThat(findPermanent(player1, "Transformative Commons").isTapped()).isFalse();
    }

    @Test
    @DisplayName("An opponent's planeswalker does not let it enter untapped")
    void opponentPlaneswalkerDoesNotCount() {
        harness.addToBattlefield(player2, new AjaniGoldmane());

        Permanent commons = harness.enterBattlefieldAndReturn(player1, new TransformativeCommons());

        assertThat(commons.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Taps for green mana")
    void tapsForGreen() {
        harness.addToBattlefield(player1, new TransformativeCommons());

        harness.activateAbility(player1, 0, 0, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(1);
    }

    @Test
    @DisplayName("Taps for blue mana")
    void tapsForBlue() {
        harness.addToBattlefield(player1, new TransformativeCommons());

        harness.activateAbility(player1, 0, 1, null, null);

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.BLUE)).isEqualTo(1);
    }
}
