package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.a.AngelOfMercy;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({KwiaVigorbloom.class, AngelOfMercy.class})
class KwiaVigorbloomTest extends BaseCardTest {

    private long lotusCount() {
        return gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> p.getCard().getName().equals("Lotus"))
                .count();
    }

    private void castAngel() {
        harness.setHand(player1, List.of(new AngelOfMercy()));
        harness.castCreature(player1, 0);
        resolveAllTriggers();
    }

    @Test
    @DisplayName("Gaining life creates an artifact Lotus token")
    void gainingLifeCreatesLotus() {
        harness.addToBattlefield(player1, new KwiaVigorbloom());
        harness.addMana(player1, ManaColor.WHITE, 5);

        castAngel();

        assertThat(lotusCount()).isEqualTo(1);
        Permanent lotus = findPermanent(player1, "Lotus");
        assertThat(lotus.getCard().hasType(CardType.ARTIFACT)).isTrue();
    }

    @Test
    @DisplayName("The ability triggers only once each turn")
    void triggersOnlyOnceEachTurn() {
        harness.addToBattlefield(player1, new KwiaVigorbloom());
        harness.addMana(player1, ManaColor.WHITE, 10);

        castAngel();
        castAngel();

        assertThat(lotusCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("Lotus taps and sacrifices itself for three mana of one chosen color")
    void lotusAddsThreeManaOfOneColor() {
        harness.addToBattlefield(player1, new KwiaVigorbloom());
        harness.addMana(player1, ManaColor.WHITE, 5);
        castAngel();

        Permanent lotus = findPermanent(player1, "Lotus");
        int lotusIndex = gd.playerBattlefields.get(player1.getId()).indexOf(lotus);
        harness.activateAbility(player1, lotusIndex, 0, null, null);
        harness.handleListChoice(player1, "GREEN");

        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.GREEN)).isEqualTo(3);
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(lotus);
    }
}
