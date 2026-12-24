package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.d.DwarvenCastleGuard;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AuronsInspiration.class, DwarvenCastleGuard.class, Cancel.class})
class AuronsInspirationTest extends BaseCardTest {

    @Test
    @DisplayName("Boosts all attacking creatures and not nonattacking creatures")
    void boostsAttackingCreatures() {
        Permanent ownAttacker = addCreatureReady(player1, new DwarvenCastleGuard());
        ownAttacker.setAttacking(true);
        Permanent nonAttacker = addCreatureReady(player1, new DwarvenCastleGuard());

        harness.setHand(player1, List.of(new AuronsInspiration()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);

        harness.castAndResolveInstant(player1, 0);

        assertThat(gqs.getEffectivePower(gd, ownAttacker)).isEqualTo(4);
        assertThat(gqs.getEffectiveToughness(gd, ownAttacker)).isEqualTo(1);
        assertThat(gqs.getEffectivePower(gd, nonAttacker)).isEqualTo(2);
    }

    @Test
    @DisplayName("The defending player can boost the opponent's attackers")
    void defendingPlayerBoostsOpponentAttackers() {
        Permanent attacker = addCreatureReady(player2, new DwarvenCastleGuard());
        attacker.setAttacking(true);
        Permanent defender = addCreatureReady(player1, new DwarvenCastleGuard());
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.setHand(player1, List.of(new AuronsInspiration()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castAndResolveInstant(player1, 0);

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, defender)).isEqualTo(2);
    }

    @Test
    @DisplayName("The affected creatures are determined on resolution and retain the boost after combat")
    void determinesAttackersOnResolution() {
        Permanent removedFromCombat = addCreatureReady(player1, new DwarvenCastleGuard());
        removedFromCombat.setAttacking(true);
        Permanent lateAttacker = addCreatureReady(player1, new DwarvenCastleGuard());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        harness.setHand(player1, List.of(new AuronsInspiration()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castInstant(player1, 0);
        removedFromCombat.setAttacking(false);
        lateAttacker.setAttacking(true);
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, removedFromCombat)).isEqualTo(2);
        assertThat(gqs.getEffectivePower(gd, lateAttacker)).isEqualTo(4);
        lateAttacker.setAttacking(false);
        removedFromCombat.setAttacking(true);
        assertThat(gqs.getEffectivePower(gd, lateAttacker)).isEqualTo(4);
        assertThat(gqs.getEffectivePower(gd, removedFromCombat)).isEqualTo(2);
    }

    @Test
    @DisplayName("Resolves with no attackers and does not boost later attackers")
    void resolvesWithNoAttackers() {
        Permanent creature = addCreatureReady(player1, new DwarvenCastleGuard());
        harness.setHand(player1, List.of(new AuronsInspiration()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castAndResolveInstant(player1, 0);

        harness.assertInGraveyard(player1, "Auron's Inspiration");
        creature.setAttacking(true);
        assertThat(gqs.getEffectivePower(gd, creature)).isEqualTo(2);
    }

    @Test
    @DisplayName("Flashback boosts attackers and exiles the spell after resolving")
    void flashbackBoostsAndExiles() {
        Permanent attacker = addCreatureReady(player1, new DwarvenCastleGuard());
        attacker.setAttacking(true);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);

        harness.setGraveyard(player1, List.of(new AuronsInspiration()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveFlashback(player1, 0, null);

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(4);
        harness.assertNotInGraveyard(player1, "Auron's Inspiration");
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .anyMatch(card -> card.getName().equals("Auron's Inspiration"));
    }

    @Test
    @DisplayName("Casting it from hand and then with flashback in the same combat boosts attackers twice")
    void handCastAndFlashbackStack() {
        Permanent attacker = addCreatureReady(player1, new DwarvenCastleGuard());
        attacker.setAttacking(true);
        attacker.setAttackTarget(player2.getId());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        AuronsInspiration inspiration = new AuronsInspiration();
        harness.setHand(player1, List.of(inspiration));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.withAutoStop(TurnStep.DECLARE_ATTACKERS, () -> {
            harness.castAndResolveInstant(player1, 0);
            harness.assertInGraveyard(player1, "Auron's Inspiration");
            harness.addMana(player1, ManaColor.WHITE, 4);
            harness.castAndResolveFlashback(player1, 0, null);
        });

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(6);
        assertThat(gqs.getEffectiveToughness(gd, attacker)).isEqualTo(1);
        harness.assertNotInGraveyard(player1, "Auron's Inspiration");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(inspiration);
    }

    @Test
    @DisplayName("A countered flashback cast boosts nothing and is still exiled")
    void counteredFlashbackIsExiled() {
        Permanent attacker = addCreatureReady(player1, new DwarvenCastleGuard());
        attacker.setAttacking(true);
        attacker.setAttackTarget(player2.getId());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);
        AuronsInspiration inspiration = new AuronsInspiration();
        harness.setGraveyard(player1, List.of(inspiration));
        harness.addMana(player1, ManaColor.WHITE, 4);
        harness.setHand(player2, List.of(new Cancel()));
        harness.addMana(player2, ManaColor.BLUE, 3);

        harness.castFlashback(player1, 0);
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, inspiration.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2);
        harness.assertNotInGraveyard(player1, "Auron's Inspiration");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(inspiration);
    }

    @Test
    @DisplayName("The attacking-creature boost wears off at end of turn")
    void boostWearsOffAtEndOfTurn() {
        Permanent attacker = addCreatureReady(player1, new DwarvenCastleGuard());
        attacker.setAttacking(true);

        harness.setHand(player1, List.of(new AuronsInspiration()));
        harness.addMana(player1, ManaColor.WHITE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.DECLARE_ATTACKERS);

        harness.castAndResolveInstant(player1, 0);
        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(4);

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.getEffectivePower(gd, attacker)).isEqualTo(2);
    }
}
