package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.c.ColossalDreadmaw;
import com.github.laxika.magicalvibes.cards.g.GodsWilling;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.l.LizardBlades;
import com.github.laxika.magicalvibes.cards.m.MirranCrusader;
import com.github.laxika.magicalvibes.cards.s.SilverKnight;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GodsWilling.class, MirranCrusader.class, SilverKnight.class, ThorinMountainKing.class,
        ColossalDreadmaw.class, GrizzlyBears.class, LeoninScimitar.class})
class ThorinMountainKingTest extends BaseCardTest {

    @Test
    @DisplayName("Thorin attaches all targeted Equipment and deals damage once after at least one attachment")
    void attachesEquipmentThenDealsDamageOnce() {
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        Permanent firstEquipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        Permanent secondEquipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        Permanent victim = addCreatureReady(player2, new ColossalDreadmaw());

        castThorin(List.of(host.getId(), firstEquipment.getId(), secondEquipment.getId()));
        resolveAllTriggers();

        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice.validIds()).contains(victim.getId());
        assertThat(firstEquipment.getAttachedTo()).isEqualTo(host.getId());
        assertThat(secondEquipment.getAttachedTo()).isEqualTo(host.getId());

        harness.handleMultiplePermanentsChosen(player1, List.of(victim.getId()));
        harness.passBothPriorities();

        assertThat(victim.getMarkedDamage()).isEqualTo(4);
    }

    @Test
    @DisplayName("Thorin can choose no Equipment and does not create the damage ability")
    void canChooseNoEquipment() {
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        Permanent victim = addCreatureReady(player2, new ColossalDreadmaw());

        castThorin(List.of(host.getId()));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(victim.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Thorin can attach Equipment without choosing a damage target")
    void canDeclineDamageTarget() {
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        Permanent victim = addCreatureReady(player2, new ColossalDreadmaw());

        castThorin(List.of(host.getId(), equipment.getId()));
        resolveAllTriggers();
        harness.handleMultiplePermanentsChosen(player1, List.of());
        resolveAllTriggers();

        assertThat(equipment.getAttachedTo()).isEqualTo(host.getId());
        assertThat(victim.getMarkedDamage()).isZero();
        assertThat(host.getMarkedDamage()).isZero();
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Equipment already attached to the chosen creature does not trigger damage")
    void alreadyAttachedEquipmentDoesNotTriggerDamage() {
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        equipment.setAttachedTo(host.getId());

        castThorin(List.of(host.getId(), equipment.getId()));
        resolveAllTriggers();

        assertThat(equipment.getAttachedTo()).isEqualTo(host.getId());
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(host.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("Thorin moves Equipment and can damage a friendly creature")
    void movesEquipmentAndDamagesFriendlyCreature() {
        Permanent previousHost = addCreatureReady(player1, new GrizzlyBears());
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        Permanent victim = addCreatureReady(player1, new ColossalDreadmaw());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        equipment.setAttachedTo(previousHost.getId());

        castThorin(List.of(host.getId(), equipment.getId()));
        resolveAllTriggers();
        harness.handleMultiplePermanentsChosen(player1, List.of(victim.getId()));
        resolveAllTriggers();

        assertThat(equipment.getAttachedTo()).isEqualTo(host.getId());
        assertThat(victim.getMarkedDamage()).isEqualTo(3);
        assertThat(previousHost.getMarkedDamage()).isZero();
    }
    @Test
    @DisplayName("Thorin still attaches legal Equipment when another Equipment target leaves")
    void ignoresEquipmentThatLeavesBeforeResolution() {
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        Permanent firstEquipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        Permanent secondEquipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        Permanent victim = addCreatureReady(player2, new ColossalDreadmaw());

        castThorin(List.of(host.getId(), firstEquipment.getId(), secondEquipment.getId()));
        harness.passBothPriorities();
        harness.getPermanentRemovalService().sacrificePermanentToGraveyard(gd, firstEquipment);
        resolveAllTriggers();
        harness.handleMultiplePermanentsChosen(player1, List.of(victim.getId()));
        resolveAllTriggers();

        assertThat(secondEquipment.getAttachedTo()).isEqualTo(host.getId());
        assertThat(victim.getMarkedDamage()).isEqualTo(3);
    }

    @Test
    @DisplayName("Damage uses the equipped creature's last known power after it leaves")
    void damageUsesLastKnownPower() {
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        Permanent victim = addCreatureReady(player2, new ColossalDreadmaw());

        castThorin(List.of(host.getId(), equipment.getId()));
        resolveAllTriggers();
        harness.handleMultiplePermanentsChosen(player1, List.of(victim.getId()));
        harness.getPermanentRemovalService().sacrificePermanentToGraveyard(gd, host);
        resolveAllTriggers();

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(victim.getMarkedDamage()).isEqualTo(3);
    }
    private void castThorin(List<java.util.UUID> targetIds) {
        harness.setHand(player1, List.of(new ThorinMountainKing()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0, targetIds);
    }

    @Test
    @CardUsed({ThorinMountainKing.class, LizardBlades.class})
    @DisplayName("An Equipment that is also a creature can be chosen for both targets and does not attach to itself")
    void equipmentCreatureCanBeBothTargets() {
        Permanent blades = addCreatureReady(player1, new LizardBlades());

        castThorin(List.of(blades.getId(), blades.getId()));
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Thorin, Mountain-king");
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(blades.getAttachedTo()).isNull();
    }

    @Test
    @DisplayName("The damage ability is the red Thorin's: protection from red stops its targeting, protection from the green creature's color only prevents the damage")
    void damageAbilityIsThorinsAndDamageTheEquippedCreatures() {
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        Permanent protectedFromRed = addCreatureReady(player2, new SilverKnight());
        Permanent protectedFromGreen = addCreatureReady(player2, new MirranCrusader());

        castThorin(List.of(host.getId(), equipment.getId()));
        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class).validIds())
                .contains(protectedFromGreen.getId()).doesNotContain(protectedFromRed.getId());
        harness.handleMultiplePermanentsChosen(player1, List.of(protectedFromGreen.getId()));
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();

        harness.assertOnBattlefield(player2, "Mirran Crusader");
        assertThat(protectedFromGreen.getMarkedDamage()).isZero();
    }

    @Test
    @DisplayName("A target that gains protection from red is illegal as the damage ability resolves, though a green creature would deal the damage")
    void protectionFromRedGainedInResponseMakesTheTargetIllegal() {
        assertThat(damageAfterVictimGainsProtection(CardColor.RED)).isZero();
        assertThat(gameLogContains("fizzles")).isTrue();
    }

    @Test
    @DisplayName("A target that gains protection from green stays legal, and the damage from the green creature is prevented")
    void protectionFromGreenGainedInResponsePreventsTheDamage() {
        assertThat(damageAfterVictimGainsProtection(CardColor.GREEN)).isZero();
        assertThat(gameLogContains("fizzles")).isFalse();
    }

    @Test
    @DisplayName("A target that gains protection from another color is dealt the damage")
    void unrelatedProtectionGainedInResponseChangesNothing() {
        assertThat(damageAfterVictimGainsProtection(CardColor.BLUE)).isEqualTo(3);
    }

    private int damageAfterVictimGainsProtection(CardColor color) {
        Permanent host = addCreatureReady(player1, new GrizzlyBears());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());
        Permanent victim = addCreatureReady(player2, new ColossalDreadmaw());
        castThorin(List.of(host.getId(), equipment.getId()));
        resolveAllTriggers();
        harness.handleMultiplePermanentsChosen(player1, List.of(victim.getId()));

        harness.setHand(player2, List.of(new GodsWilling()));
        harness.addMana(player2, ManaColor.WHITE, 1);
        harness.passPriority(player1);
        harness.castInstant(player2, 0, victim.getId());
        harness.passBothPriorities();
        harness.handleListChoice(player2, color.name());
        harness.getGameService().handleInteractionAnswer(gd, player2,
                new InteractionAnswer.ScryOrder(List.of(0), List.of()));
        resolveAllTriggers();
        assertThat(gd.stack).isEmpty();
        return victim.getMarkedDamage();
    }
}
