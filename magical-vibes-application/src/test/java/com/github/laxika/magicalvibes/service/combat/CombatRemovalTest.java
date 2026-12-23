package com.github.laxika.magicalvibes.service.combat;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Spec for {@link CombatRemoval}: what removing a permanent from combat leaves of the blocks it was part of. */
@CardUsed(GrizzlyBears.class)
class CombatRemovalTest extends BaseCardTest {

    @Test
    @DisplayName("CR 506.4: a removed attacker is blocked by no creature, and its former blocker stays a blocking creature")
    void removedAttackerIsNoLongerBlocked() {
        Permanent removed = attacking();
        Permanent other = attacking();
        Permanent blocker = blocking(removed, other);
        removed.setBandId(UUID.randomUUID());

        CombatRemoval.removeFromCombat(gd, removed);

        assertThat(removed.isAttacking()).isFalse();
        assertThat(removed.getBandId()).isNull();
        assertThat(blocker.isBlocking()).isTrue();
        assertThat(blocker.getBlockingTargetIds()).containsExactly(other.getId());
        assertThat(blocker.getBlockingTargets()).containsExactly(1);
        assertThat(gqs.isBlockedByAnyCreature(gd, removed)).isFalse();
    }

    @Test
    @DisplayName("A blocker of only the removed attacker stays a blocking creature that blocks nothing")
    void blockerOfOnlyTheRemovedAttackerStaysBlocking() {
        Permanent removed = attacking();
        Permanent blocker = blocking(removed);

        CombatRemoval.removeFromCombat(gd, removed);

        assertThat(blocker.isBlocking()).isTrue();
        assertThat(blocker.getBlockingTargetIds()).isEmpty();
        assertThat(blocker.getBlockingTargets()).isEmpty();
    }

    @Test
    @DisplayName("CR 509.1h: an attacker stays blocked once its last blocker is removed from combat")
    void attackerStaysBlockedWithoutItsLastBlocker() {
        Permanent attacker = attacking();
        Permanent first = blocking(attacker);
        Permanent last = blocking(attacker);

        CombatRemoval.removeFromCombat(gd, first);
        assertThat(attacker.isBlockedWithoutBlockers()).isFalse();
        assertThat(gqs.isBlockedByAnyCreature(gd, attacker)).isTrue();

        CombatRemoval.removeFromCombat(gd, last);
        assertThat(attacker.isBlockedWithoutBlockers()).isTrue();
        assertThat(last.isBlocking()).isFalse();
        assertThat(last.getBlockingTargetIds()).isEmpty();
    }

    private Permanent attacking() {
        Permanent attacker = addCreatureReady(player1, new GrizzlyBears());
        attacker.setAttacking(true);
        return attacker;
    }

    private Permanent blocking(Permanent... attackers) {
        Permanent blocker = addCreatureReady(player2, new GrizzlyBears());
        blocker.setBlocking(true);
        for (Permanent attacker : attackers) {
            blocker.addBlockingTarget(gd.playerBattlefields.get(player1.getId()).indexOf(attacker));
            blocker.addBlockingTargetId(attacker.getId());
        }
        return blocker;
    }
}
