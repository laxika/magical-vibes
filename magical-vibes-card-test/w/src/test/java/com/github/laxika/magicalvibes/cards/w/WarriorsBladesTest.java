package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({WarriorsBlades.class, GrizzlyBears.class})
class WarriorsBladesTest extends BaseCardTest {

    private void addCastingMana() {
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
    }

    @Test
    @DisplayName("Entering deals 3 damage to a target player and its controller gains 3 life")
    void etbDamagesPlayerAndGainsLife() {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new WarriorsBlades()));
        addCastingMana();

        harness.castArtifact(player1, 0, player2.getId());
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Warrior's Blades");
        harness.assertLife(player2, 17);
        harness.assertLife(player1, 23);
    }

    @Test
    @DisplayName("Entering deals 3 damage to a target creature")
    void etbDamagesCreature() {
        harness.setLife(player1, 20);
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new WarriorsBlades()));
        addCastingMana();

        harness.castArtifact(player1, 0, bears.getId());
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
        harness.assertLife(player1, 23);
    }

    @Test
    @DisplayName("Equipped creature gets +2/+1")
    void equippedCreatureGetsBoost() {
        Permanent blades = addCreatureReady(player1, new WarriorsBlades());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        blades.setAttachedTo(bears.getId());

        assertThat(gqs.getEffectivePower(gd, bears)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, bears)).isEqualTo(3);
    }

    @Test
    @DisplayName("Equip costs {3} for a creature without +1/+1 counters")
    void equipCostsThreeWithoutCounters() {
        Permanent blades = addCreatureReady(player1, new WarriorsBlades());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, bears.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        assertThat(blades.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("Equip costs {1} less for each +1/+1 counter on the targeted creature")
    void equipReducedByCountersOnTarget() {
        Permanent blades = addCreatureReady(player1, new WarriorsBlades());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 2);
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.passBothPriorities();

        assertThat(blades.getAttachedTo()).isEqualTo(bears.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Equip costs nothing for a creature with three or more +1/+1 counters")
    void equipFreeWithManyCounters() {
        Permanent blades = addCreatureReady(player1, new WarriorsBlades());
        Permanent bears = addCreatureReady(player1, new GrizzlyBears());
        bears.setCounterCount(CounterType.PLUS_ONE_PLUS_ONE, 4);

        harness.activateAbility(player1, 0, null, bears.getId());
        harness.passBothPriorities();

        assertThat(blades.getAttachedTo()).isEqualTo(bears.getId());
    }
}
