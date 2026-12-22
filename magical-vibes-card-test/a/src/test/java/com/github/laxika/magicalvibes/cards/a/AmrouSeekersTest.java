package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.CrimsonWisps;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({AmrouSeekers.class, AshcoatBear.class, AmrouScout.class, AssemblyWorker.class,
        CrimsonWisps.class, AlterReality.class})
class AmrouSeekersTest extends BaseCardTest {

    @Test
    @DisplayName("Amrou Seekers cannot be blocked by a nonartifact nonwhite creature")
    void cannotBeBlockedByNonartifactNonwhiteCreature() {
        Permanent seekers = attackingSeekers();
        Permanent blocker = addCreatureReady(player2, new AshcoatBear());

        prepareDeclareBlockers();

        assertThatThrownBy(() -> declareBlock(blocker, seekers))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can only be blocked by artifact creatures or white creatures");
    }

    @Test
    @DisplayName("Amrou Seekers can be blocked by a white creature")
    void canBeBlockedByWhiteCreature() {
        Permanent seekers = attackingSeekers();
        Permanent blocker = addCreatureReady(player2, new AmrouScout());

        prepareDeclareBlockers();
        declareBlock(blocker, seekers);

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Amrou Seekers can be blocked by an artifact creature")
    void canBeBlockedByArtifactCreature() {
        Permanent seekers = attackingSeekers();
        Permanent blocker = addCreatureReady(player2, new AssemblyWorker());

        prepareDeclareBlockers();
        declareBlock(blocker, seekers);

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Amrou Seekers can be blocked by white and artifact creatures together")
    void canBeBlockedByWhiteAndArtifactCreaturesTogether() {
        Permanent seekers = attackingSeekers();
        Permanent whiteBlocker = addCreatureReady(player2, new AmrouScout());
        Permanent artifactBlocker = addCreatureReady(player2, new AssemblyWorker());

        prepareDeclareBlockers();
        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0), new BlockerAssignment(1, 0)));

        assertThat(whiteBlocker.isBlocking()).isTrue();
        assertThat(artifactBlocker.isBlocking()).isTrue();
        assertThat(whiteBlocker.getBlockingTargetIds()).containsExactly(seekers.getId());
        assertThat(artifactBlocker.getBlockingTargetIds()).containsExactly(seekers.getId());
    }

    @Test
    @DisplayName("An eligible blocker does not let a nonartifact nonwhite creature also block Amrou Seekers")
    void rejectsIneligibleBlockerAlongsideEligibleBlocker() {
        attackingSeekers();
        addCreatureReady(player2, new AmrouScout());
        addCreatureReady(player2, new AshcoatBear());

        prepareDeclareBlockers();

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0), new BlockerAssignment(1, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can only be blocked by artifact creatures or white creatures");
    }

    @Test
    @DisplayName("A white creature that has become red cannot block Amrou Seekers")
    void whiteCreatureTurnedRedCannotBlock() {
        Permanent seekers = attackingSeekers();
        Permanent blocker = addCreatureReady(player2, new AmrouScout());
        harness.setHand(player1, List.of(new CrimsonWisps()));
        harness.addMana(player1, ManaColor.RED, 1);
        harness.castAndResolveInstant(player1, 0, blocker.getId());

        prepareDeclareBlockers();

        assertThatThrownBy(() -> declareBlock(blocker, seekers))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("can only be blocked by artifact creatures or white creatures");
    }

    @Test
    @DisplayName("Changing white to green in Amrou Seekers's text lets a green creature block it")
    void greenCreatureCanBlockAfterTextChange() {
        Permanent seekers = attackingSeekers();
        Permanent blocker = addCreatureReady(player2, new AshcoatBear());
        changeWhiteToGreen(seekers);

        prepareDeclareBlockers();
        declareBlock(blocker, seekers);

        assertThat(blocker.isBlocking()).isTrue();
    }

    @Test
    @DisplayName("Changing white to green in Amrou Seekers's text stops a white creature from blocking it")
    void whiteCreatureCannotBlockAfterTextChange() {
        Permanent seekers = attackingSeekers();
        Permanent blocker = addCreatureReady(player2, new AmrouScout());
        changeWhiteToGreen(seekers);

        prepareDeclareBlockers();

        assertThatThrownBy(() -> declareBlock(blocker, seekers))
                .isInstanceOf(IllegalStateException.class);
    }

    private void changeWhiteToGreen(Permanent target) {
        harness.setHand(player1, List.of(new AlterReality()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castAndResolveInstant(player1, 0, target.getId());
        harness.handleListChoice(player1, "WHITE");
        harness.handleListChoice(player1, "GREEN");
    }

    private Permanent attackingSeekers() {
        Permanent seekers = addCreatureReady(player1, new AmrouSeekers());
        seekers.setAttacking(true);
        return seekers;
    }

    private void declareBlock(Permanent blocker, Permanent attacker) {
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(
                gd.playerBattlefields.get(player2.getId()).indexOf(blocker),
                gd.playerBattlefields.get(player1.getId()).indexOf(attacker))));
    }
}
