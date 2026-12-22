package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.ChandraNalaar;
import com.github.laxika.magicalvibes.cards.i.InvasionOfKamigawa;
import com.github.laxika.magicalvibes.cards.r.RagingGoblin;
import com.github.laxika.magicalvibes.cards.r.RooftopSaboteurs;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AnabaShaman.class, RagingGoblin.class, ChandraNalaar.class,
        InvasionOfKamigawa.class, RooftopSaboteurs.class, AnHavvaTownship.class})
class AnabaShamanTest extends BaseCardTest {

    @Test
    @DisplayName("Ability deals 1 damage to target player")
    void deals1DamageToPlayer() {
        harness.setLife(player2, 20);
        addCreatureReady(player1, new AnabaShaman());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("Ability can deal 1 damage to its controller")
    void deals1DamageToItsController() {
        harness.setLife(player1, 20);
        addCreatureReady(player1, new AnabaShaman());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, player1.getId());
        harness.passBothPriorities();

        harness.assertLife(player1, 19);
    }

    @Test
    @DisplayName("Ability deals 1 damage to target creature, killing a 1/1")
    void deals1DamageKilling1Toughness() {
        addCreatureReady(player1, new AnabaShaman());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Raging Goblin");
        harness.assertInGraveyard(player2, "Raging Goblin");
    }

    @Test
    @DisplayName("Ability deals 1 damage to target creature, 2/2 survives")
    void deals1DamageDoesNotKill2Toughness() {
        addCreatureReady(player1, new AnabaShaman());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new AnabaShaman());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player2, "Anaba Shaman");
        assertThat(target.getMarkedDamage()).isEqualTo(1);
    }

    @Test
    @DisplayName("Ability deals 1 damage to target planeswalker")
    void deals1DamageToPlaneswalker() {
        addCreatureReady(player1, new AnabaShaman());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new ChandraNalaar());
        target.setCounterCount(CounterType.LOYALTY, 3);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
    }

    @Test
    @DisplayName("Ability deals 1 damage to target battle")
    void deals1DamageToBattle() {
        addCreatureReady(player1, new AnabaShaman());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new InvasionOfKamigawa());
        target.setProtectorPlayerId(player2.getId());
        target.setCounterCount(CounterType.DEFENSE, 4);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        harness.passBothPriorities();

        assertThat(target.getCounterCount(CounterType.DEFENSE)).isEqualTo(3);
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(target);
    }

    @Test
    @DisplayName("Ability fizzles if its target leaves before resolution")
    void fizzlesIfTargetLeavesBeforeResolution() {
        addCreatureReady(player1, new AnabaShaman());
        Permanent target = harness.addToBattlefieldAndReturn(player2, new RagingGoblin());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, target.getId());
        gd.playerBattlefields.get(player2.getId()).remove(target);
        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(gameLogContains("fizzles")).isTrue();
    }

    @Test
    @DisplayName("Activating taps the creature, spends the mana, and puts the ability on the stack")
    void activatingTapsAndPutsOnStack() {
        Permanent shaman = addCreatureReady(player1, new AnabaShaman());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, player2.getId());

        assertThat(shaman.isTapped()).isTrue();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isZero();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Cannot activate without the {R} mana")
    void cannotActivateWithoutMana() {
        addCreatureReady(player1, new AnabaShaman());

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot activate with only non-red mana")
    void cannotActivateWithOnlyNonRedMana() {
        addCreatureReady(player1, new AnabaShaman());
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot activate with summoning sickness")
    void cannotActivateWithSummoningSickness() {
        harness.addToBattlefield(player1, new AnabaShaman());
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("summoning sick");
    }

    @Test
    @DisplayName("Cannot activate when already tapped")
    void cannotActivateWhenTapped() {
        Permanent shaman = addCreatureReady(player1, new AnabaShaman());
        shaman.tap();
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");
    }

    @Test
    @DisplayName("Ability can target Anaba Shaman itself")
    void canDamageItself() {
        Permanent shaman = addCreatureReady(player1, new AnabaShaman());
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, shaman.getId());
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Anaba Shaman");
        assertThat(shaman.getMarkedDamage()).isEqualTo(1);
        assertThat(shaman.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Ability resolves even if Anaba Shaman leaves the battlefield")
    void resolvesAfterSourceLeavesBattlefield() {
        Permanent shaman = addCreatureReady(player1, new AnabaShaman());
        harness.setLife(player2, 20);
        harness.addMana(player1, ManaColor.RED, 1);

        harness.activateAbility(player1, 0, null, player2.getId());
        gd.playerBattlefields.get(player1.getId()).remove(shaman);
        gd.playerGraveyards.get(player1.getId()).add(shaman.getCard());
        harness.passBothPriorities();

        harness.assertLife(player2, 19);
        harness.assertInGraveyard(player1, "Anaba Shaman");
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Activation requires a target and does not pay costs without one")
    void cannotActivateWithoutTarget() {
        Permanent shaman = addCreatureReady(player1, new AnabaShaman());
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, null))
                .isInstanceOf(IllegalStateException.class);

        assertThat(shaman.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Cannot target a noncreature land, and no costs are paid")
    void cannotTargetLand() {
        Permanent shaman = addCreatureReady(player1, new AnabaShaman());
        Permanent land = harness.addToBattlefieldAndReturn(player2, new AnHavvaTownship());
        harness.addMana(player1, ManaColor.RED, 1);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, land.getId()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(shaman.isTapped()).isFalse();
        assertThat(gd.playerManaPools.get(player1.getId()).get(ManaColor.RED)).isEqualTo(1);
        assertThat(gd.stack).isEmpty();
    }

}
