package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.e.EarthElemental;
import com.github.laxika.magicalvibes.cards.s.SkyshroudFalcon;
import com.github.laxika.magicalvibes.cards.s.SpinedWurm;
import com.github.laxika.magicalvibes.cards.w.WallOfBlossoms;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TetsukoUmezawaPursuer.class, SkyshroudFalcon.class, SpinedWurm.class, WallOfBlossoms.class,
        EarthElemental.class})
class TetsukoUmezawaPursuerTest extends BaseCardTest {

    @Test
    @DisplayName("An opponent's blocker with toughness 1 deals its controller 1 damage")
    void toughnessOneBlockerTriggers() {
        Permanent attacker = addCreatureReady(player1, new SpinedWurm());
        attacker.setAttacking(true);
        addCreatureReady(player2, new SkyshroudFalcon());
        harness.addToBattlefield(player1, new TetsukoUmezawaPursuer());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveAllTriggers();

        harness.assertLife(player2, 19);
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("An opponent's blocker with power 0 but high toughness triggers")
    void powerZeroBlockerTriggers() {
        Permanent attacker = addCreatureReady(player1, new SpinedWurm());
        attacker.setAttacking(true);
        addCreatureReady(player2, new WallOfBlossoms());
        harness.addToBattlefield(player1, new TetsukoUmezawaPursuer());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));
        resolveAllTriggers();

        harness.assertLife(player2, 19);
    }

    @Test
    @DisplayName("An opponent's blocker with power and toughness above 1 does not trigger")
    void largeBlockerDoesNotTrigger() {
        Permanent attacker = addCreatureReady(player1, new SpinedWurm());
        attacker.setAttacking(true);
        addCreatureReady(player2, new EarthElemental());
        harness.addToBattlefield(player1, new TetsukoUmezawaPursuer());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("Its controller's own small blocker does not trigger")
    void ownBlockerDoesNotTrigger() {
        Permanent attacker = addCreatureReady(player1, new SpinedWurm());
        attacker.setAttacking(true);
        addCreatureReady(player2, new SkyshroudFalcon());
        harness.addToBattlefield(player2, new TetsukoUmezawaPursuer());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 0)));

        assertThat(gd.stack).isEmpty();
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 20);
    }
}
