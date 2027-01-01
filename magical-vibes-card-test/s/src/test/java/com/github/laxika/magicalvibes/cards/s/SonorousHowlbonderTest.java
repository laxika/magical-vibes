package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.c.CavernWhisperer;
import com.github.laxika.magicalvibes.cards.d.DurableCoilbug;
import com.github.laxika.magicalvibes.cards.h.HeartlessAct;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.networking.message.BlockerAssignment;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({SonorousHowlbonder.class, CavernWhisperer.class, DurableCoilbug.class, HeartlessAct.class})
class SonorousHowlbonderTest extends BaseCardTest {

    private Permanent addReadyAttacker(Player player, Card card) {
        Permanent creature = addCreatureReady(player, card);
        creature.setAttacking(true);
        return creature;
    }

    @Test
    void sonorousHowlbonderNeedsThreeBlockersItself() {
        addReadyAttacker(player1, new SonorousHowlbonder());
        addCreatureReady(player2, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());

        prepareDeclareBlockers(player1);

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("3 or more creatures");
    }

    @Test
    void grantsThreeBlockerRequirementToYourOtherMenaceCreatures() {
        addCreatureReady(player1, new SonorousHowlbonder());
        addReadyAttacker(player1, new CavernWhisperer());
        addCreatureReady(player2, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());

        prepareDeclareBlockers(player1);

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 1),
                new BlockerAssignment(1, 1))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("3 or more creatures");
    }

    @Test
    void doesNotAffectYourCreaturesWithoutMenace() {
        addCreatureReady(player1, new SonorousHowlbonder());
        addReadyAttacker(player1, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());

        prepareDeclareBlockers(player1);

        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
    }

    @Test
    void doesNotAffectOpponentMenaceCreatures() {
        addCreatureReady(player1, new SonorousHowlbonder());
        addCreatureReady(player1, new DurableCoilbug());
        addCreatureReady(player1, new DurableCoilbug());
        addReadyAttacker(player2, new CavernWhisperer());

        prepareDeclareBlockers(player2);

        gs.declareBlockers(gd, player1, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0)));
    }

    @Test
    void canBeBlockedByExactlyThreeCreatures() {
        addReadyAttacker(player1, new SonorousHowlbonder());
        addCreatureReady(player2, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());

        prepareDeclareBlockers(player1);

        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0),
                new BlockerAssignment(2, 0)));
    }

    @Test
    void canBeBlockedByMoreThanThreeCreatures() {
        addReadyAttacker(player1, new SonorousHowlbonder());
        addCreatureReady(player2, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());

        prepareDeclareBlockers(player1);

        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0),
                new BlockerAssignment(2, 0),
                new BlockerAssignment(3, 0)));
    }

    @Test
    void mayRemainUnblockedEvenWhenThreeBlockersAreAvailable() {
        addReadyAttacker(player1, new SonorousHowlbonder());
        addCreatureReady(player2, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());

        prepareDeclareBlockers(player1);

        gs.declareBlockers(gd, player2, List.of());
    }

    @Test
    void multipleHowlbondersDoNotIncreaseTheRequirementBeyondThree() {
        addCreatureReady(player1, new SonorousHowlbonder());
        addReadyAttacker(player1, new SonorousHowlbonder());
        addCreatureReady(player2, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());

        prepareDeclareBlockers(player1);

        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 1),
                new BlockerAssignment(1, 1),
                new BlockerAssignment(2, 1)));
    }

    @Test
    void appliesToMenaceGrantedByACounter() {
        addCreatureReady(player1, new SonorousHowlbonder());
        Permanent attacker = addReadyAttacker(player1, new DurableCoilbug());
        attacker.setCounterCount(CounterType.MENACE, 1);
        addCreatureReady(player2, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());

        prepareDeclareBlockers(player1);

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 1),
                new BlockerAssignment(1, 1))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("3 or more creatures");
    }

    @Test
    void stopsApplyingWhenTheMenaceCounterIsRemoved() {
        addCreatureReady(player1, new SonorousHowlbonder());
        Permanent attacker = addReadyAttacker(player1, new DurableCoilbug());
        attacker.setCounterCount(CounterType.MENACE, 1);
        addCreatureReady(player2, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());

        prepareDeclareBlockers(player1);

        assertThatThrownBy(() -> gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 1),
                new BlockerAssignment(1, 1))))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("3 or more creatures");

        attacker.setCounterCount(CounterType.MENACE, 0);
        gs.declareBlockers(gd, player2, List.of(new BlockerAssignment(0, 1)));
    }

    @Test
    void otherMenaceCreaturesNeedOnlyTwoBlockersAfterHowlbonderDies() {
        Permanent source = addCreatureReady(player1, new SonorousHowlbonder());
        Permanent attacker = addCreatureReady(player1, new CavernWhisperer());
        addCreatureReady(player2, new DurableCoilbug());
        addCreatureReady(player2, new DurableCoilbug());

        harness.setHand(player2, List.of(new HeartlessAct()));
        harness.addMana(player2, ManaColor.BLACK, 2);
        harness.castModalInstant(player2, 0, 0, List.of(source.getId()));
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Sonorous Howlbonder");

        attacker.setAttacking(true);
        prepareDeclareBlockers(player1);

        gs.declareBlockers(gd, player2, List.of(
                new BlockerAssignment(0, 0),
                new BlockerAssignment(1, 0)));
    }
}
