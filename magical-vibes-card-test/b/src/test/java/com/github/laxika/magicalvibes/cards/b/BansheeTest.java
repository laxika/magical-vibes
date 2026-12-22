package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.AweStrike;
import com.github.laxika.magicalvibes.cards.s.Squire;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Banshee.class, Squire.class, AweStrike.class})
class BansheeTest extends BaseCardTest {

    @Test
    @DisplayName("Deals the rounded-down half to the target and rounded-up half to its controller")
    void dealsRoundedHalvesToTargetPlayerAndController() {
        addCreatureReady(player1, new Banshee());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.activateAbility(player1, 0, 5, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 18);
        harness.assertLife(player1, 17);
    }

    @Test
    @DisplayName("With X equal to 1, deals no damage to the target and 1 damage to its controller")
    void roundsTargetHalfDownToZeroWhenXIsOne() {
        addCreatureReady(player1, new Banshee());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, 1, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
        harness.assertLife(player1, 19);
    }

    @Test
    @DisplayName("Deals the rounded-down half to a creature")
    void dealsRoundedDownHalfToCreature() {
        addCreatureReady(player1, new Banshee());
        harness.setLife(player1, 20);
        harness.addToBattlefield(player2, new Squire());
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.activateAbility(player1, 0, 5, harness.getPermanentId(player2, "Squire"));
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Squire");
        harness.assertLife(player1, 17);
    }

    @Test
    @DisplayName("Does not deal controller damage when the target becomes illegal")
    void fizzlesWithoutControllerDamageWhenTargetLeaves() {
        addCreatureReady(player1, new Banshee());
        harness.setLife(player1, 20);
        harness.addToBattlefield(player2, new Squire());
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.activateAbility(player1, 0, 5, harness.getPermanentId(player2, "Squire"));
        gd.playerBattlefields.get(player2.getId()).clear();
        harness.passBothPriorities();

        harness.assertLife(player1, 20);
        assertThat(gameLogContains("fizzles")).isTrue();
    }

    @Test
    @DisplayName("With X equal to 0, deals no damage but still taps")
    void zeroXDealsNoDamageButStillTapsSource() {
        var banshee = addCreatureReady(player1, new Banshee());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);

        harness.activateAbility(player1, 0, 0, player2.getId());

        assertThat(banshee.isTapped()).isTrue();
        harness.passBothPriorities();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("An even X deals equal halves to the target and its controller")
    void evenXDealsEqualHalves() {
        addCreatureReady(player1, new Banshee());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.BLACK, 4);

        harness.activateAbility(player1, 0, 4, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Targeting its controller deals both halves to that player")
    void targetingControllerDealsBothHalvesToThatPlayer() {
        addCreatureReady(player1, new Banshee());
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.activateAbility(player1, 0, 5, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 15);
    }

    @Test
    @DisplayName("The ability still deals its damage after Banshee leaves the battlefield")
    void abilityStillResolvesAfterSourceLeavesBattlefield() {
        addCreatureReady(player1, new Banshee());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.BLACK, 5);

        harness.activateAbility(player1, 0, 5, player2.getId());
        gd.playerBattlefields.get(player1.getId()).clear();
        harness.passBothPriorities();

        harness.assertLife(player1, 17);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("Both halves are one instance of damage, so preventing the next damage it would deal prevents both")
    void preventingNextDamagePreventsBothHalves() {
        Permanent banshee = addCreatureReady(player1, new Banshee());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new AweStrike()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.castAndResolveInstant(player1, 0, banshee.getId());

        harness.addMana(player1, ManaColor.BLACK, 5);
        harness.activateAbility(player1, 0, 5, player2.getId());
        harness.passBothPriorities();

        harness.assertLife(player2, 20);
        // Awe Strike's controller gains the 2 and the 3 damage prevented.
        harness.assertLife(player1, 25);
    }

    @Test
    @DisplayName("Cannot be activated while summoning sick")
    void cannotActivateWhileSummoningSick() {
        harness.addToBattlefield(player1, new Banshee());
        harness.addMana(player1, ManaColor.BLACK, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot be activated again while tapped")
    void cannotActivateAgainWhileTapped() {
        addCreatureReady(player1, new Banshee());
        harness.addMana(player1, ManaColor.BLACK, 4);
        harness.activateAbility(player1, 0, 2, player2.getId());
        harness.passBothPriorities();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, 2, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }
}
