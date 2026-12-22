package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.b.BludgeonBrawl;
import com.github.laxika.magicalvibes.cards.l.LeoninScimitar;
import com.github.laxika.magicalvibes.cards.m.MycosynthWellspring;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AdelbertSteiner.class, BludgeonBrawl.class, LeoninScimitar.class, MycosynthWellspring.class})
class AdelbertSteinerTest extends BaseCardTest {

    @Test
    @DisplayName("Adelbert Steiner gets +1/+1 for each Equipment you control")
    void getsBoostForEachControlledEquipment() {
        Permanent steiner = harness.addToBattlefieldAndReturn(player1, new AdelbertSteiner());
        harness.addToBattlefield(player1, new LeoninScimitar());
        harness.addToBattlefield(player1, new LeoninScimitar());

        assertThat(gqs.getEffectivePower(gd, steiner)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, steiner)).isEqualTo(3);
    }

    @Test
    @DisplayName("Opponent-controlled Equipment does not boost Adelbert Steiner")
    void opponentEquipmentDoesNotCount() {
        Permanent steiner = harness.addToBattlefieldAndReturn(player1, new AdelbertSteiner());
        harness.addToBattlefield(player2, new LeoninScimitar());
        harness.addToBattlefield(player2, new LeoninScimitar());

        assertThat(gqs.getEffectivePower(gd, steiner)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, steiner)).isEqualTo(1);
    }

    @Test
    @DisplayName("An artifact counts only while another effect makes it an Equipment")
    void countsArtifactMadeEquipmentByAnotherEffect() {
        Permanent steiner = harness.addToBattlefieldAndReturn(player1, new AdelbertSteiner());
        harness.addToBattlefield(player1, new MycosynthWellspring());

        assertThat(gqs.getEffectivePower(gd, steiner)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, steiner)).isEqualTo(1);

        harness.addToBattlefield(player2, new BludgeonBrawl());

        assertThat(gqs.getEffectivePower(gd, steiner)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, steiner)).isEqualTo(2);
    }

    @Test
    @DisplayName("The boost shrinks when an Equipment leaves the battlefield")
    void boostUpdatesWhenEquipmentLeavesTheBattlefield() {
        Permanent steiner = harness.addToBattlefieldAndReturn(player1, new AdelbertSteiner());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, new LeoninScimitar());

        assertThat(gqs.getEffectivePower(gd, steiner)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, steiner)).isEqualTo(2);

        gd.playerBattlefields.get(player1.getId()).remove(equipment);
        harness.setGraveyard(player1, java.util.List.of(equipment.getCard()));

        assertThat(gqs.getEffectivePower(gd, steiner)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, steiner)).isEqualTo(1);
    }

    @Test
    @DisplayName("Equipment counts for its current controller, regardless of its owner or what it is attached to")
    void boostUsesCurrentEquipmentControllerRatherThanOwnerOrAttachment() {
        Permanent steiner = harness.addToBattlefieldAndReturn(player1, new AdelbertSteiner());
        Permanent opposingSteiner = harness.addToBattlefieldAndReturn(player2, new AdelbertSteiner());
        LeoninScimitar card = new LeoninScimitar();
        card.setOwnerId(player1.getId());
        Permanent equipment = harness.addToBattlefieldAndReturn(player1, card);
        equipment.setAttachedTo(opposingSteiner.getId());

        assertThat(gqs.getEffectivePower(gd, steiner)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, steiner)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, opposingSteiner)).isEqualTo(3);
        assertThat(gqs.getEffectiveToughness(gd, opposingSteiner)).isEqualTo(2);

        gd.playerBattlefields.get(player1.getId()).remove(equipment);
        gd.playerBattlefields.get(player2.getId()).add(equipment);

        assertThat(gqs.getEffectivePower(gd, steiner)).isEqualTo(2);
        assertThat(gqs.getEffectiveToughness(gd, steiner)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, opposingSteiner)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, opposingSteiner)).isEqualTo(3);
    }

    @Test
    @DisplayName("Lifelink gains life equal to the Equipment-boosted combat damage")
    void lifelinkGainsLifeEqualToEquipmentBoostedCombatDamage() {
        Permanent steiner = addCreatureReady(player1, new AdelbertSteiner());
        harness.addToBattlefield(player1, new LeoninScimitar());
        harness.addToBattlefield(player1, new LeoninScimitar());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        steiner.setAttacking(true);
        harness.forceActivePlayer(player1);

        harness.resolveCombatDamage();

        harness.assertLife(player1, 24);
        harness.assertLife(player2, 16);
    }
}
