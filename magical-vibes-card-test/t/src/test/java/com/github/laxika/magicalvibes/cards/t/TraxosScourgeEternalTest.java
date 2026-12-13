package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.s.ShortSword;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({TraxosScourgeEternal.class, ShortSword.class, GrizzlyBears.class, Shock.class})
class TraxosScourgeEternalTest extends BaseCardTest {

    @Test
    @DisplayName("Doesn't untap during its controller's untap step")
    void doesNotUntapDuringUntapStep() {
        Permanent traxos = addTappedTraxos();

        harness.performUntapStep(player1);

        assertThat(traxos.isTapped()).isTrue();
    }

    @Test
    @DisplayName("Casting an artifact spell untaps Traxos before the spell resolves")
    void artifactSpellUntaps() {
        Permanent traxos = addTappedTraxos();
        harness.setHand(player1, List.of(new ShortSword()));
        harness.addMana(player1, ManaColor.COLORLESS, 1);

        harness.castArtifact(player1, 0);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();

        assertThat(traxos.isTapped()).isFalse();
        assertThat(gd.stack).hasSize(1);
    }

    @Test
    @DisplayName("Casting a creature spell untaps Traxos")
    void creatureSpellUntaps() {
        Permanent traxos = addTappedTraxos();
        harness.setHand(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.GREEN, 2);

        harness.castCreature(player1, 0);
        harness.passBothPriorities();

        assertThat(traxos.isTapped()).isFalse();
    }

    @Test
    @DisplayName("Casting a noncreature, nonartifact spell doesn't trigger")
    void instantDoesNotTrigger() {
        Permanent traxos = addTappedTraxos();
        harness.setHand(player1, List.of(new Shock()));
        harness.addMana(player1, ManaColor.RED, 1);

        harness.castInstant(player1, 0, player2.getId());

        assertThat(gd.stack).hasSize(1);
        assertThat(traxos.isTapped()).isTrue();
    }

    @Test
    @DisplayName("An opponent's creature spell doesn't trigger")
    void opponentSpellDoesNotTrigger() {
        Permanent traxos = addTappedTraxos();
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.setHand(player2, List.of(new GrizzlyBears()));
        harness.addMana(player2, ManaColor.GREEN, 2);

        harness.castCreature(player2, 0);

        assertThat(gd.stack).hasSize(1);
        assertThat(traxos.isTapped()).isTrue();
    }

    private Permanent addTappedTraxos() {
        Permanent perm = harness.addToBattlefieldAndReturn(player1, new TraxosScourgeEternal());
        perm.setSummoningSick(false);
        perm.tap();
        return perm;
    }
}
