package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.d.DarksteelColossus;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FaridehsFireball.class, DarksteelColossus.class, ChandraNalaar.class})
class FaridehsFireballTest extends BaseCardTest {

    @Test
    @DisplayName("Deals 5 damage to a creature, then 2 damage to each player on a low roll")
    void lowRollDealsDamageToEachPlayer() {
        harness.forceDieRolls(9);
        Permanent target = addCreatureReady(player2, new DarksteelColossus());
        castAt(target);

        assertThat(target.getMarkedDamage()).isEqualTo(5);
        assertThat(gd.getLife(player1.getId())).isEqualTo(18);
        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("Deals 5 damage to a planeswalker, then 2 damage to each opponent on a high roll")
    void highRollDealsDamageToEachOpponent() {
        harness.forceDieRolls(10);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        target.setCounterCount(CounterType.LOYALTY, 10);
        castAt(target);

        assertThat(target.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        assertThat(gd.getLife(player1.getId())).isEqualTo(20);
        assertThat(gd.getLife(player2.getId())).isEqualTo(18);
    }

    @Test
    @DisplayName("A roll of 1 damages each player even when the target planeswalker dies")
    void lowestRollStillDamagesPlayersAfterLethalPlaneswalkerDamage() {
        harness.forceDieRolls(1);
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        target.setCounterCount(CounterType.LOYALTY, 5);

        castAt(target);

        harness.assertNotOnBattlefield(player2, "Chandra Nalaar");
        harness.assertInGraveyard(player2, "Chandra Nalaar");
        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("A roll of 20 damages only opponents when targeting your own creature")
    void highestRollCanTargetOwnCreature() {
        harness.forceDieRolls(20);
        Permanent target = addCreatureReady(player1, new DarksteelColossus());

        castAt(target);

        assertThat(target.getMarkedDamage()).isEqualTo(5);
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("No die is rolled and no player is dealt damage when the only target has left the battlefield")
    void illegalTargetStopsTheEntireSpell() {
        Permanent target = addCreatureReady(player2, new DarksteelColossus());
        harness.setHand(player1, List.of(new FaridehsFireball()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castInstant(player1, 0, target.getId());

        gd.playerBattlefields.get(player2.getId()).remove(target);
        gd.playerHands.get(player2.getId()).add(target.getCard());
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
        harness.assertInGraveyard(player1, "Farideh's Fireball");
        assertThat(gd.stack).isEmpty();
        assertThat(harness.diceRolled()).isEmpty();
    }

    private void castAt(Permanent target) {
        harness.setHand(player1, List.of(new FaridehsFireball()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castAndResolveInstant(player1, 0, target.getId());
    }
}
