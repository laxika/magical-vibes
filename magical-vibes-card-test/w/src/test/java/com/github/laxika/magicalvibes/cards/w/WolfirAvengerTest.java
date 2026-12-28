package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.WaitingEffects;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({WolfirAvenger.class})
class WolfirAvengerTest extends BaseCardTest {

    @Test
    @DisplayName("Paying {1}{G} grants a regeneration shield")
    void payGrantsRegenerationShield() {
        Permanent avenger = addCreatureReady(player1, new WolfirAvenger());
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(avenger.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Regeneration shield saves Wolfir Avenger from lethal combat damage")
    void regenerationSavesFromLethalCombatDamage() {
        Permanent avenger = addCreatureReady(player1, new WolfirAvenger());
        WaitingEffects.addRegenerationShields(gd, avenger.getId(), 1);
        avenger.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new WolfirAvenger());
        attacker.setAttacking(true);
        blockAttackerAt(avenger, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Wolfir Avenger");
        assertThat(avenger.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(avenger.getId())).isEqualTo(0);
    }

    @Test
    @DisplayName("Wolfir Avenger dies in combat without a regeneration shield")
    void diesWithoutRegenerationShield() {
        Permanent avenger = addCreatureReady(player1, new WolfirAvenger());
        avenger.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new WolfirAvenger());
        attacker.setAttacking(true);
        blockAttackerAt(avenger, 0);

        resolveCombat(player2);

        harness.assertNotOnBattlefield(player1, "Wolfir Avenger");
        harness.assertInGraveyard(player1, "Wolfir Avenger");
    }

    @Test
    @DisplayName("Flash allows casting during an opponent's combat")
    void canCastDuringOpponentsCombat() {
        harness.setHand(player1, List.of(new WolfirAvenger()));
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.BEGINNING_OF_COMBAT);
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Wolfir Avenger");
        harness.assertNotInHand(player1, "Wolfir Avenger");
    }

    @Test
    @DisplayName("A tapped, summoning-sick Avenger can activate regeneration")
    void canRegenerateWhileTappedAndSummoningSick() {
        Permanent avenger = harness.addToBattlefieldAndReturn(player1, new WolfirAvenger());
        avenger.setSummoningSick(true);
        avenger.tap();
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(avenger.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Activated regeneration saves a blocker and removes it from combat")
    void activatedRegenerationSavesBlocker() {
        Permanent avenger = addCreatureReady(player1, new WolfirAvenger());
        Permanent attacker = addCreatureReady(player2, new WolfirAvenger());
        attacker.setAttacking(true);
        avenger.setBlocking(true);
        blockAttackerAt(avenger, 0);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Wolfir Avenger");
        harness.assertInGraveyard(player2, "Wolfir Avenger");
        assertThat(avenger.isTapped()).isTrue();
        assertThat(avenger.isBlocking()).isFalse();
        assertThat(blockedPositions(avenger)).isEmpty();
        assertThat(avenger.getMarkedDamage()).isZero();
        assertThat(gd.regenerationShieldCount(avenger.getId())).isZero();
    }

    @Test
    @DisplayName("Creating a regeneration shield does not tap or heal the creature")
    void creatingShieldDoesNotRegenerateImmediately() {
        Permanent avenger = addCreatureReady(player1, new WolfirAvenger());
        avenger.setMarkedDamage(1);
        harness.addMana(player1, ManaColor.GREEN, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(avenger.getId())).isEqualTo(1);
        assertThat(avenger.isTapped()).isFalse();
        assertThat(avenger.getMarkedDamage()).isEqualTo(1);
    }
}
