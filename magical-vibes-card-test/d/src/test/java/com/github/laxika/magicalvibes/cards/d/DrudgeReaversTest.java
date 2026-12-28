package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.a.AshcoatBear;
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

@CardUsed({DrudgeReavers.class, AshcoatBear.class})
class DrudgeReaversTest extends BaseCardTest {

    @Test
    @DisplayName("Flash allows Drudge Reavers to be cast during an opponent's combat")
    void flashAllowsCastingDuringOpponentsCombat() {
        harness.setHand(player1, List.of(new DrudgeReavers()));
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.clearPriorityPassed();
        harness.passPriority(player2);

        harness.castCreature(player1, 0);

        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Drudge Reavers");
    }

    @Test
    @DisplayName("{B} grants Drudge Reavers a regeneration shield")
    void activationGrantsRegenerationShield() {
        Permanent reavers = addCreatureReady(player1, new DrudgeReavers());
        harness.addMana(player1, ManaColor.BLACK, 1);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(reavers.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("A regeneration shield saves Drudge Reavers from lethal combat damage")
    void regenerationSavesFromLethalCombatDamage() {
        Permanent reavers = addCreatureReady(player1, new DrudgeReavers());
        WaitingEffects.addRegenerationShields(gd, reavers.getId(), 1);
        reavers.setBlocking(true);

        Permanent attacker = addCreatureReady(player2, new AshcoatBear());
        attacker.setAttacking(true);
        blockAttackerAt(reavers, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Drudge Reavers");
        assertThat(reavers.isTapped()).isTrue();
        assertThat(gd.regenerationShieldCount(reavers.getId())).isZero();
    }

    @Test
    @DisplayName("Regeneration can be activated while tapped and summoning sick")
    void regenerationCanBeActivatedWhileTappedAndSummoningSick() {
        Permanent reavers = harness.addToBattlefieldAndReturn(player1, new DrudgeReavers());
        reavers.setSummoningSick(true);
        reavers.tap();
        harness.addMana(player1, ManaColor.BLACK, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.regenerationShieldCount(reavers.getId())).isEqualTo(2);
        assertThat(reavers.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Resolving regeneration does not tap the creature until lethal damage")
    void resolvedRegenerationProtectsFromLethalCombatDamage() {
        Permanent reavers = addCreatureReady(player1, new DrudgeReavers());
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(reavers.isTapped()).isFalse();
        reavers.setBlocking(true);
        Permanent attacker = addCreatureReady(player2, new AshcoatBear());
        attacker.setAttacking(true);
        blockAttackerAt(reavers, 0);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Drudge Reavers");
        harness.assertInGraveyard(player2, "Ashcoat Bear");
        assertThat(reavers.isTapped()).isTrue();
        assertThat(reavers.getMarkedDamage()).isZero();
        assertThat(reavers.isBlocking()).isFalse();
        assertThat(blockedPositions(reavers)).isEmpty();
        assertThat(gd.regenerationShieldCount(reavers.getId())).isZero();
    }
}
