package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.cards.c.CrawWurm;
import com.github.laxika.magicalvibes.cards.h.HonorGuard;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({YouthfulKnight.class, HonorGuard.class, CrawWurm.class})
class YouthfulKnightTest extends BaseCardTest {

    // ===== Casting =====

    @Test
    @DisplayName("Casting puts it on the stack as CREATURE_SPELL")
    void castingPutsOnStack() {
        harness.castFromHand(player1, new YouthfulKnight(), "{1}{W}");

        GameData gd = harness.getGameData();
        assertThat(gd.stack).hasSize(1);
        StackEntry entry = gd.stack.getFirst();
        assertThat(entry.getEntryType()).isEqualTo(StackEntryType.CREATURE_SPELL);
    }

    @Test
    @DisplayName("Cannot cast without enough mana")
    void cannotCastWithoutEnoughMana() {
        harness.setHand(player1, List.of(new YouthfulKnight()));

        assertThatThrownBy(() -> harness.castCreature(player1, 0))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Not enough mana");
    }

    // ===== Resolving =====

    @Test
    @DisplayName("Resolving puts Youthful Knight onto the battlefield")
    void resolvingPutsOnBattlefield() {
        harness.castFromHand(player1, new YouthfulKnight(), "{1}{W}");
        harness.passBothPriorities();

        GameData gd = harness.getGameData();
        assertThat(gd.stack).isEmpty();
        harness.assertOnBattlefield(player1, "Youthful Knight");
    }

    @Test
    @DisplayName("Enters battlefield with summoning sickness")
    void entersBattlefieldWithSummoningSickness() {
        harness.castFromHand(player1, new YouthfulKnight(), "{1}{W}");
        harness.passBothPriorities();

        Permanent perm = findPermanent(player1, "Youthful Knight");
        assertThat(perm.isSummoningSick()).isTrue();
    }

    // ===== First strike in combat =====

    @Test
    @DisplayName("First strike kills a 1/1 before it deals regular damage")
    void firstStrikeKillsBeforeRegularDamage() {
        // Youthful Knight (2/1 first strike) attacks, blocked by a 1/1
        Permanent attacker = addCreatureReady(player1, new YouthfulKnight());
        attacker.setAttacking(true);

        Permanent blocker = addCreatureReady(player2, new HonorGuard());
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        resolveCombat();

        // Youthful Knight deals 2 first strike damage → kills 1/1 before it can deal damage
        // Youthful Knight survives
        harness.assertOnBattlefield(player1, "Youthful Knight");
        harness.assertInGraveyard(player2, "Honor Guard");
    }

    @Test
    @DisplayName("Youthful Knight dies to a 6/4 blocker despite first strike")
    void diesTo6_4BlockerDespiteFirstStrike() {
        // Youthful Knight (2/1 first strike) attacks, blocked by Craw Wurm (6/4).
        Permanent blocker = addCreatureReady(player2, new CrawWurm());

        Permanent attacker = addCreatureReady(player1, new YouthfulKnight());
        attacker.setAttacking(true);
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        resolveCombat();

        // First strike deals 2, so the blocker survives; regular damage then kills Youthful Knight.
        harness.assertNotOnBattlefield(player1, "Youthful Knight");
        harness.assertInGraveyard(player1, "Youthful Knight");
        harness.assertOnBattlefield(player2, "Craw Wurm");
    }

    @Test
    @DisplayName("First strike also applies when Youthful Knight blocks")
    void firstStrikeAppliesWhenBlocking() {
        Permanent blocker = addCreatureReady(player1, new YouthfulKnight());
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        Permanent attacker = addCreatureReady(player2, new HonorGuard());
        attacker.setAttacking(true);

        resolveCombat(player2);

        harness.assertOnBattlefield(player1, "Youthful Knight");
        harness.assertInGraveyard(player2, "Honor Guard");
    }

    @Test
    @DisplayName("An unblocked Youthful Knight deals damage only once")
    void unblockedFirstStrikerDealsDamageOnlyOnce() {
        harness.setLife(player2, 20);
        Permanent attacker = addCreatureReady(player1, new YouthfulKnight());
        attacker.setAttacking(true);

        resolveCombat();

        harness.assertLife(player2, 18);
        harness.assertOnBattlefield(player1, "Youthful Knight");
    }

    @Test
    @DisplayName("Two Youthful Knights deal first strike damage simultaneously")
    void firstStrikersDealDamageSimultaneously() {
        harness.setLife(player2, 20);
        Permanent attacker = addCreatureReady(player1, new YouthfulKnight());
        attacker.setAttacking(true);
        Permanent blocker = addCreatureReady(player2, new YouthfulKnight());
        blocker.setBlocking(true);
        blocker.addBlockingTarget(0);

        resolveCombat();

        harness.assertNotOnBattlefield(player1, "Youthful Knight");
        harness.assertNotOnBattlefield(player2, "Youthful Knight");
        harness.assertInGraveyard(player1, "Youthful Knight");
        harness.assertInGraveyard(player2, "Youthful Knight");
        harness.assertLife(player2, 20);
    }
}

