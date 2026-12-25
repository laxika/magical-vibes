package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GiantGrowth;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.s.Shatter;
import com.github.laxika.magicalvibes.cards.u.Unsummon;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AmyRose.class, GiantGrowth.class, GrizzlyBears.class, LeoninScimitar.class, Shatter.class, Unsummon.class})
class AmyRoseTest extends BaseCardTest {

    @Test
    @DisplayName("Attaches the target Equipment to Amy, then boosts another attacker by her increased power")
    void attachesEquipmentAndBoostsAnotherAttackerByAmysPower() {
        Permanent amy = addCreatureReady(player1, new AmyRose());
        Permanent otherAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        declareAttackers(List.of(0, 1));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiPermanentChoice.class);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .contains(equipment.getId())
                .doesNotContain(amy.getId(), otherAttacker.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .contains(otherAttacker.getId())
                .doesNotContain(amy.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(otherAttacker.getId()));
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(amy.getId());
        assertThat(gqs.getEffectivePower(gd, amy)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, otherAttacker)).isEqualTo(6);
    }

    @Test
    @DisplayName("Can choose no Equipment and still boost another attacker, but not a nonattacking creature")
    void canDeclineEquipmentAndStillBoostAnotherAttacker() {
        Permanent amy = addCreatureReady(player1, new AmyRose());
        Permanent otherAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent nonattacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        declareAttackers(List.of(0, 1));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .contains(otherAttacker.getId())
                .doesNotContain(amy.getId(), nonattacker.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(otherAttacker.getId()));
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isNull();
        assertThat(gqs.getEffectivePower(gd, otherAttacker)).isEqualTo(5);
        assertThat(gqs.getEffectiveToughness(gd, otherAttacker)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, nonattacker)).isEqualTo(2);
    }

    @Test
    @DisplayName("Can attach the Equipment without choosing another attacker")
    void canAttachEquipmentWithoutChoosingAnotherAttacker() {
        Permanent amy = addCreatureReady(player1, new AmyRose());
        Permanent otherAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        declareAttackers(List.of(0, 1));
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(amy.getId());
        assertThat(gqs.getEffectivePower(gd, amy)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, otherAttacker)).isEqualTo(2);
    }

    @Test
    @DisplayName("Does nothing when neither target is chosen")
    void canDeclineBothTargets() {
        Permanent amy = addCreatureReady(player1, new AmyRose());
        Permanent otherAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        declareAttackers(List.of(0, 1));
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.handleMultiplePermanentsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isNull();
        assertThat(gqs.getEffectivePower(gd, amy)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, otherAttacker)).isEqualTo(2);
    }

    @Test
    @DisplayName("Moves an opponent's Equipment from the creature it equips to Amy without changing its controller")
    void movesOpponentsEquipmentFromItsPreviousWearerWithoutChangingControl() {
        Permanent amy = addCreatureReady(player1, new AmyRose());
        Permanent otherAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent previousWearer = addCreatureReady(player2, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player2, new LeoninScimitar());
        equipment.setAttachedTo(previousWearer.getId());

        declareAttackers(List.of(0, 1));
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(otherAttacker.getId()));
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(amy.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(equipment);
        assertThat(gqs.getEffectivePower(gd, previousWearer)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, amy)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, otherAttacker)).isEqualTo(6);
    }

    @Test
    @DisplayName("Still attaches the Equipment when the other target attacker leaves before resolution")
    void stillAttachesEquipmentWhenOtherAttackerLeavesBeforeResolution() {
        Permanent amy = addCreatureReady(player1, new AmyRose());
        Permanent otherAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        declareAttackers(List.of(0, 1));
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(otherAttacker.getId()));
        harness.castAndResolveInstant(player1, 0, otherAttacker.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(otherAttacker);
        assertThat(equipment.getAttachedTo()).isEqualTo(amy.getId());
        assertThat(gqs.getEffectivePower(gd, amy)).isEqualTo(4);
    }

    @Test
    @DisplayName("Uses Amy's last known power and leaves the Equipment where it is when she leaves before resolution")
    void usesAmysLastKnownPowerWhenSheLeavesBeforeResolution() {
        Permanent amy = addCreatureReady(player1, new AmyRose());
        Permanent otherAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        harness.setHand(player1, List.of(new Unsummon()));
        harness.addMana(player1, ManaColor.BLUE, 1);

        declareAttackers(List.of(0, 1));
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(otherAttacker.getId()));
        harness.castAndResolveInstant(player1, 0, amy.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(amy);
        assertThat(equipment.getAttachedTo()).isNull();
        assertThat(gqs.getEffectivePower(gd, otherAttacker)).isEqualTo(5);
    }

    @Test
    @DisplayName("Still boosts the other attacker by Amy's power when the target Equipment is destroyed in response")
    void stillBoostsOtherAttackerWhenEquipmentIsDestroyedInResponse() {
        Permanent amy = addCreatureReady(player1, new AmyRose());
        Permanent otherAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        harness.setHand(player1, List.of(new Shatter()));
        harness.addMana(player1, ManaColor.RED, 2);

        declareAttackers(List.of(0, 1));
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(otherAttacker.getId()));
        harness.castAndResolveInstant(player1, 0, equipment.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(equipment);
        assertThat(gqs.getEffectivePower(gd, amy)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, otherAttacker)).isEqualTo(5);
    }

    @Test
    @DisplayName("X counts a power increase Amy gets while the ability is on the stack")
    void readsAmysPowerAsTheAbilityResolves() {
        Permanent amy = addCreatureReady(player1, new AmyRose());
        Permanent otherAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        harness.setHand(player1, List.of(new GiantGrowth()));
        harness.addMana(player1, ManaColor.GREEN, 1);

        declareAttackers(List.of(0, 1));
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));
        harness.handleMultiplePermanentsChosen(player1, List.of(otherAttacker.getId()));
        harness.castAndResolveInstant(player1, 0, amy.getId());
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, amy)).isEqualTo(7);
        assertThat(gqs.getEffectivePower(gd, otherAttacker)).isEqualTo(9);
        assertThat(gqs.getEffectiveToughness(gd, otherAttacker)).isEqualTo(2);
    }

    @Test
    @DisplayName("Boosts another attacker when there is no Equipment on the battlefield")
    void boostsAnotherAttackerWithNoEquipmentOnTheBattlefield() {
        Permanent amy = addCreatureReady(player1, new AmyRose());
        Permanent otherAttacker = addCreatureReady(player1, new GrizzlyBears());

        declareAttackers(List.of(0, 1));
        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .contains(otherAttacker.getId())
                .doesNotContain(amy.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(otherAttacker.getId()));
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, amy)).isEqualTo(3);
        assertThat(gqs.getEffectivePower(gd, otherAttacker)).isEqualTo(5);
    }

    @Test
    @DisplayName("Attaches the Equipment when Amy attacks alone")
    void attachesEquipmentWhenAttackingAlone() {
        Permanent amy = addCreatureReady(player1, new AmyRose());
        Permanent nonattacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        declareAttackers(List.of(0));
        harness.handleMultiplePermanentsChosen(player1, List.of(equipment.getId()));
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(amy.getId());
        assertThat(gqs.getEffectivePower(gd, amy)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, nonattacker)).isEqualTo(2);
    }

    @Test
    @DisplayName("Does not trigger when only another creature attacks")
    void doesNotTriggerWhenOnlyAnotherCreatureAttacks() {
        addCreatureReady(player1, new AmyRose());
        Permanent otherAttacker = addCreatureReady(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        declareAttackers(List.of(1));

        assertThat(gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(equipment.getAttachedTo()).isNull();
        assertThat(gqs.getEffectivePower(gd, otherAttacker)).isEqualTo(2);
    }
}
