package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.b.BantCharm;
import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Ornithopter;
import com.github.laxika.magicalvibes.cards.q.QasaliAmbusher;
import com.github.laxika.magicalvibes.cards.r.RafiqOfTheMany;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({DragonfireBlade.class, BantCharm.class, GiantGrowth.class, GrizzlyBears.class, Ornithopter.class, QasaliAmbusher.class, RafiqOfTheMany.class})
class DragonfireBladeTest extends BaseCardTest {

    @Test
    @DisplayName("Equipped creature gets +2/+2 and hexproof from monocolored")
    void equippedCreatureGetsBoostAndMonocoloredHexproof() {
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        Permanent blade = addDragonfireBladeReady(player2);
        blade.setAttachedTo(creature.getId());

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(4);
        assertThat(harness.opponentsInstantCanTarget(creature, CardColor.RED)).isFalse();

        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, creature.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Multicolored spells can target the equipped creature")
    void multicoloredSpellsCanTargetEquippedCreature() {
        Permanent creature = addCreatureReady(player2, new GrizzlyBears());
        Permanent blade = addDragonfireBladeReady(player2);
        blade.setAttachedTo(creature.getId());
        harness.setHand(player1, List.of(new BantCharm()));
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.BLUE, 1);

        harness.castInstant(player1, 0, 1, creature.getId());
        harness.passBothPriorities();

        harness.assertNotOnBattlefield(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Equip costs {3} for a one-color creature")
    void equipCostsThreeForOneColorCreature() {
        Permanent blade = addDragonfireBladeReady(player1);
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.activateAbility(player1, 0, null, creature.getId());
        harness.passBothPriorities();

        assertThat(blade.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Equip costs {2} for a two-color creature")
    void equipCostsTwoForTwoColorCreature() {
        Permanent blade = addDragonfireBladeReady(player1);
        Permanent creature = addCreatureReady(player1, new QasaliAmbusher());
        harness.addMana(player1, ManaColor.WHITE, 2);

        harness.activateAbility(player1, 0, null, creature.getId());
        harness.passBothPriorities();

        assertThat(blade.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("Equip costs {4} for a colorless creature")
    void equipCostsFourForColorlessCreature() {
        Permanent blade = addDragonfireBladeReady(player1);
        Permanent creature = addCreatureReady(player1, new Ornithopter());
        harness.addMana(player1, ManaColor.WHITE, 3);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, creature.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
        assertThat(blade.getAttachedTo()).isNull();
    }

    private Permanent addDragonfireBladeReady(Player player) {
        return addCreatureReady(player, new DragonfireBlade());
    }

    @Test
    void equipSucceedsForColorlessCreatureWithFourMana() {
        Permanent blade = addDragonfireBladeReady(player1);
        Permanent creature = addCreatureReady(player1, new Ornithopter());
        harness.addMana(player1, ManaColor.WHITE, 4);

        harness.activateAbility(player1, 0, null, creature.getId());
        harness.passBothPriorities();

        assertThat(blade.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(4);
    }

    @Test
    void equipCostsOneForThreeColorCreature() {
        Permanent blade = addDragonfireBladeReady(player1);
        Permanent creature = addCreatureReady(player1, new RafiqOfTheMany());
        harness.addMana(player1, ManaColor.WHITE, 1);

        harness.activateAbility(player1, 0, null, creature.getId());
        harness.passBothPriorities();

        assertThat(blade.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    void controllerCanTargetEquippedCreatureWithMonocoloredSpell() {
        Permanent creature = addCreatureReady(player1, new GrizzlyBears());
        Permanent blade = addDragonfireBladeReady(player1);
        blade.setAttachedTo(creature.getId());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        harness.castInstant(player1, 0, creature.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(7);
        assertThat(gqs.getEffectiveToughness(gd, creature)).isEqualTo(7);
    }

    @Test
    void reequippingMovesBoostAndHexproofToNewCreature() {
        Permanent blade = addDragonfireBladeReady(player1);
        Permanent first = addCreatureReady(player1, new GrizzlyBears());
        Permanent second = addCreatureReady(player1, new GrizzlyBears());
        blade.setAttachedTo(first.getId());
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.activateAbility(player1, 0, null, second.getId());
        harness.passBothPriorities();

        assertThat(blade.getAttachedTo()).isEqualTo(second.getId());
        assertThat(gqs.getEffectivePower(gd, first)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, first)).isEqualTo(2);
        assertThat(harness.opponentsInstantCanTarget(first, CardColor.RED)).isTrue();
        assertThat(gqs.getEffectivePower(gd, second)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, second)).isEqualTo(4);
        assertThat(harness.opponentsInstantCanTarget(second, CardColor.RED)).isFalse();
    }
}
