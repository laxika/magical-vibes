package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.c.CrawWurm;
import com.github.laxika.magicalvibes.cards.g.GiselaBladeOfGoldnight;
import com.github.laxika.magicalvibes.cards.m.MoorlandInquisitor;
import com.github.laxika.magicalvibes.cards.p.Pyroclasm;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.Prevention;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DivineDeflection.class, MoorlandInquisitor.class, GiselaBladeOfGoldnight.class, CrawWurm.class, Pyroclasm.class})
class DivineDeflectionTest extends BaseCardTest {

    @Test
    @DisplayName("Prevents combat damage to the controller and deals it to the target player")
    void preventsDamageToControllerAndDealsToTarget() {
        castDeflection(3, player2.getId());

        Permanent attacker = addAttacker(player2);

        runCombatDamage();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        assertThat(attacker.getMarkedDamage()).isZero();
        assertThat(Prevention.nextShieldsLeft(gd)).containsExactly(1);
    }

    @Test
    @DisplayName("Prevents combat damage to a permanent the controller controls and deals it to the target")
    void preventsDamageToControlledPermanent() {
        castDeflection(3, player2.getId());

        Permanent attacker = addAttacker(player2);
        Permanent blocker = harness.addToBattlefieldAndReturn(player1, new MoorlandInquisitor());
        blocker.setSummoningSick(false);
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 0);

        runCombatDamage();

        // The 2 damage the attacker would deal to the blocker is prevented...
        assertThat(blocker.getMarkedDamage()).isZero();
        // ...and Divine Deflection deals that much to its target instead.
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(18);
        assertThat(Prevention.nextShieldsLeft(gd)).containsExactly(1);
        assertThat(attacker.getMarkedDamage()).isEqualTo(2);
    }

    @Test
    @DisplayName("Prevented damage can be dealt to a target creature, killing it")
    void dealsPreventedDamageToTargetCreature() {
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new MoorlandInquisitor());

        castDeflection(2, victim.getId());
        addAttacker(player2);

        runCombatDamage();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(20);
        harness.assertInGraveyard(player2, "Moorland Inquisitor");
    }

    @Test
    @DisplayName("Excess damage beyond X is dealt normally and the shield is consumed")
    void excessDamageIsNotPrevented() {
        castDeflection(1, player2.getId());

        addAttacker(player2);

        runCombatDamage();

        assertThat(gd.playerLifeTotals.get(player1.getId())).isEqualTo(19);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(19);
        assertThat(Prevention.nextShieldsLeft(gd)).isEmpty();
    }

    @Test
    @DisplayName("The shield wears off at end of turn")
    void shieldClearedAtEndOfTurn() {
        castDeflection(3, player2.getId());
        assertThat(Prevention.nextShieldsLeft(gd)).hasSize(1);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(Prevention.nextShieldsLeft(gd)).isEmpty();
    }

    @Test
    @DisplayName("X=0 creates no shield")
    void xZeroCreatesNoShield() {
        castDeflection(0, player2.getId());

        assertThat(Prevention.nextShieldsLeft(gd)).isEmpty();
    }

    @Test
    @DisplayName("Gisela doubles the damage Divine Deflection deals to the opponent")
    void reflectedPlayerDamageIsDoubledByGisela() {
        harness.addToBattlefield(player1, new GiselaBladeOfGoldnight());
        castDeflection(1, player2.getId());
        addAttacker(player2);

        runCombatDamage();
        // Gisela's half prevention and the shield both apply; player1 orders them (CR 616.1).
        PendingInteraction.ColorChoice choice = gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class);
        assertThat(choice.playerId()).isEqualTo(player1.getId());
        harness.handleListChoice(player1, choice.options().stream()
                .filter(option -> option.startsWith("Prevent half the damage")).findFirst().orElseThrow());

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 18);
    }

    @Test
    @DisplayName("The resolved shield still prevents damage when its target leaves the battlefield")
    void resolvedShieldSurvivesTargetLeavingBattlefield() {
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new MoorlandInquisitor());
        castDeflection(2, victim.getId());
        gd.playerBattlefields.get(player2.getId()).remove(victim);
        gd.playerGraveyards.get(player2.getId()).add(victim.getCard());
        addAttacker(player2);

        runCombatDamage();

        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("An illegal target on resolution prevents the shield from being created")
    void illegalTargetOnResolutionCreatesNoShield() {
        Permanent victim = harness.addToBattlefieldAndReturn(player2, new MoorlandInquisitor());
        harness.setHand(player1, List.of(new DivineDeflection()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.castInstant(player1, 0, 2, victim.getId());
        gd.playerBattlefields.get(player2.getId()).remove(victim);
        gd.playerGraveyards.get(player2.getId()).add(victim.getCard());
        harness.passBothPriorities();
        addAttacker(player2);

        runCombatDamage();

        harness.assertLife(player1, 18);
        harness.assertLife(player2, 20);
    }

    @Test
    @DisplayName("One combat damage step uses the shared shield up once and Divine Deflection deals all it prevented at once")
    void sharedByAllDamageOfACombatDamageStep() {
        castDeflection(3, player2.getId());
        addAttacker(player2);
        addAttacker(player2);
        Permanent blocker = addCreatureReady(player1, new MoorlandInquisitor());
        blocker.setBlocking(true);
        blockAttackerAt(blocker, 1);

        runCombatDamage();

        // 2 to the player and 2 to the blocker, 3 of it prevented (CR 615.7).
        assertThat(20 - gd.getLife(player1.getId()) + blocker.getMarkedDamage()).isEqualTo(1);
        harness.assertLife(player2, 17);
        assertThat(Prevention.nextShieldsLeft(gd)).isEmpty();
    }

    @Test
    @DisplayName("A spell's damage to several of your creatures at once uses the shared shield up once")
    void sharedByAllDamageOfASpell() {
        Permanent first = addCreatureReady(player1, new CrawWurm());
        Permanent second = addCreatureReady(player1, new CrawWurm());
        castDeflection(3, player2.getId());

        harness.setHand(player1, List.of(new Pyroclasm()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveSorcery(player1, 0, 0);

        assertThat(first.getMarkedDamage() + second.getMarkedDamage()).isEqualTo(1);
        harness.assertLife(player2, 17);
        assertThat(Prevention.nextShieldsLeft(gd)).isEmpty();
    }

    /** Casts Divine Deflection from player1's hand for the given X at the given target and resolves it. */
    private void castDeflection(int xValue, java.util.UUID targetId) {
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setHand(player1, List.of(new DivineDeflection()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, xValue);

        harness.castInstant(player1, 0, xValue, targetId);
        harness.passBothPriorities();
    }

    /** Adds an attacking Moorland Inquisitor (2/2) for the given player and makes them the active player. */
    private Permanent addAttacker(com.github.laxika.magicalvibes.model.Player player) {
        Permanent attacker = harness.addToBattlefieldAndReturn(player, new MoorlandInquisitor());
        attacker.setSummoningSick(false);
        attacker.setAttacking(true);
        harness.forceActivePlayer(player);
        return attacker;
    }

    private void runCombatDamage() {
        harness.forceStep(TurnStep.DECLARE_BLOCKERS);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }
}
