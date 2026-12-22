package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.e.EnsouledScimitar;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AuriokWindwalker.class, EnsouledScimitar.class, AuriokChampion.class})
class AuriokWindwalkerTest extends BaseCardTest {

    @Test
    @DisplayName("Taps to attach target Equipment to target creature")
    void attachesTargetEquipmentToTargetCreature() {
        Permanent windwalker = addReadyWindwalker(player1);
        Permanent equipment = addEquipment(player1);
        Permanent creature = addCreatureReady(player1, new AuriokChampion());

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(equipment.getId(), creature.getId()));
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(windwalker.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Can move Equipment from one creature to another")
    void canMoveEquipmentBetweenCreatures() {
        addReadyWindwalker(player1);
        Permanent equipment = addEquipment(player1);
        Permanent firstCreature = addCreatureReady(player1, new AuriokChampion());
        Permanent secondCreature = addCreatureReady(player1, new AuriokChampion());
        equipment.setAttachedTo(firstCreature.getId());

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(equipment.getId(), secondCreature.getId()));
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(secondCreature.getId());
    }

    @Test
    @DisplayName("Cannot target an Equipment an opponent controls")
    void cannotTargetAnOpponentEquipment() {
        addReadyWindwalker(player1);
        Permanent opponentEquipment = addEquipment(player2);
        Permanent creature = addCreatureReady(player1, new AuriokChampion());

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 0, List.of(opponentEquipment.getId(), creature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a creature an opponent controls")
    void cannotTargetAnOpponentCreature() {
        addReadyWindwalker(player1);
        Permanent equipment = addEquipment(player1);
        Permanent opponentCreature = addCreatureReady(player2, new AuriokChampion());

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 0, List.of(equipment.getId(), opponentCreature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a non-Equipment permanent as the Equipment")
    void cannotTargetANonEquipmentAsTheEquipmentTarget() {
        addReadyWindwalker(player1);
        Permanent nonEquipment = addCreatureReady(player1, new AuriokChampion());
        Permanent creature = addCreatureReady(player1, new AuriokChampion());

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 0, List.of(nonEquipment.getId(), creature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    private Permanent addReadyWindwalker(Player player) {
        return addCreatureReady(player, new AuriokWindwalker());
    }

    @Test
    @DisplayName("Attaching Equipment to the creature it already equips does not change its timestamp")
    void attachingToTheSameCreatureDoesNotChangeEquipmentTimestamp() {
        addReadyWindwalker(player1);
        Permanent equipment = addEquipment(player1);
        Permanent creature = addCreatureReady(player1, new AuriokChampion());
        equipment.setAttachedTo(creature.getId());
        equipment.setTimestamp(gd.nextTimestamp());
        long originalTimestamp = equipment.getTimestamp();

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(equipment.getId(), creature.getId()));
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(creature.getId());
        assertThat(equipment.getTimestamp()).isEqualTo(originalTimestamp);
    }

    @Test
    @DisplayName("An Equipment that is also a creature does not become attached")
    void cannotAttachAnimatedEquipment() {
        addReadyWindwalker(player1);
        Permanent equipment = addEquipment(player1);
        Permanent creature = addCreatureReady(player1, new AuriokChampion());
        animateEquipmentAtIndexOne();

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(equipment.getId(), creature.getId()));
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("Can attach Equipment to another Equipment that is a creature")
    void attachesEquipmentToAnimatedEquipment() {
        addReadyWindwalker(player1);
        Permanent animated = addEquipment(player1);
        Permanent equipment = addEquipment(player1);
        animateEquipmentAtIndexOne();

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(equipment.getId(), animated.getId()));
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(animated.getId());
    }

    @Test
    @DisplayName("An animated Equipment can be chosen for both targets and does not become attached to itself")
    void animatedEquipmentCanBeBothTargets() {
        Permanent windwalker = addReadyWindwalker(player1);
        Permanent equipment = addEquipment(player1);
        animateEquipmentAtIndexOne();

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(equipment.getId(), equipment.getId()));

        assertThat(windwalker.isTapped()).isTrue();
        assertThat(gd.stack).hasSize(1);

        harness.passBothPriorities();

        assertThat(gd.stack).isEmpty();
        assertThat(equipment.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("Cannot activate while summoning sick")
    void cannotActivateWhileSummoningSick() {
        harness.addToBattlefield(player1, new AuriokWindwalker());
        Permanent equipment = addEquipment(player1);
        Permanent creature = addCreatureReady(player1, new AuriokChampion());

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 0, List.of(equipment.getId(), creature.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Cannot target a noncreature permanent as the creature")
    void cannotTargetANonCreatureAsTheCreatureTarget() {
        addReadyWindwalker(player1);
        Permanent equipment = addEquipment(player1);
        Permanent otherEquipment = addEquipment(player1);

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 0, List.of(equipment.getId(), otherEquipment.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Can attach Equipment to Auriok Windwalker itself during an opponent's turn")
    void attachesToItselfDuringOpponentsTurn() {
        Permanent windwalker = addReadyWindwalker(player1);
        Permanent equipment = addEquipment(player1);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(equipment.getId(), windwalker.getId()));
        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(windwalker.getId());
    }

    @Test
    @DisplayName("The ability still resolves after Auriok Windwalker leaves the battlefield")
    void resolvesAfterWindwalkerLeaves() {
        Permanent windwalker = addReadyWindwalker(player1);
        Permanent equipment = addEquipment(player1);
        Permanent creature = addCreatureReady(player1, new AuriokChampion());
        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(equipment.getId(), creature.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(windwalker);

        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(creature.getId());
    }

    @Test
    @DisplayName("Equipment stays where it is if an opponent gains control of the target creature")
    void doesNotMoveWhenCreatureChangesController() {
        addReadyWindwalker(player1);
        Permanent equipment = addEquipment(player1);
        Permanent originalHost = addCreatureReady(player1, new AuriokChampion());
        Permanent newHost = addCreatureReady(player1, new AuriokChampion());
        equipment.setAttachedTo(originalHost.getId());
        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(equipment.getId(), newHost.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(newHost);
        gd.playerBattlefields.get(player2.getId()).add(newHost);

        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(originalHost.getId());
    }

    @Test
    @DisplayName("Equipment stays where it is if an opponent gains control of it")
    void doesNotMoveWhenEquipmentChangesController() {
        addReadyWindwalker(player1);
        Permanent equipment = addEquipment(player1);
        Permanent originalHost = addCreatureReady(player1, new AuriokChampion());
        Permanent newHost = addCreatureReady(player1, new AuriokChampion());
        equipment.setAttachedTo(originalHost.getId());
        harness.activateAbilityWithMultiTargets(player1, 0, 0, List.of(equipment.getId(), newHost.getId()));
        gd.playerBattlefields.get(player1.getId()).remove(equipment);
        gd.playerBattlefields.get(player2.getId()).add(equipment);

        harness.passBothPriorities();

        assertThat(equipment.getAttachedTo()).isEqualTo(originalHost.getId());
    }

    /** Resolves the animation ability of the Ensouled Scimitar that is player1's second permanent. */
    private void animateEquipmentAtIndexOne() {
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.activateAbility(player1, 1, 0, null, null);
        harness.passBothPriorities();
    }

    private Permanent addEquipment(Player player) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player, new EnsouledScimitar());
        permanent.setSummoningSick(false);
        return permanent;
    }
}
