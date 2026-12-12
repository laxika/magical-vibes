package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.m.Millstone;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TheTheoristJaceBeleren.class, GrizzlyBears.class, Millstone.class, Island.class})
class TheTheoristJaceBelerenTest extends BaseCardTest {

    @Test
    @DisplayName("Controller draws a card at the beginning of an opponent's draw step")
    void drawsOnOpponentsDrawStep() {
        addReady(player1, new TheTheoristJaceBeleren()).setCounterCount(CounterType.LOYALTY, 4);
        int handBefore = gd.playerHands.get(player1.getId()).size();

        advanceToDraw(player2);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
    }

    @Test
    @DisplayName("Does not draw an extra card on its controller's own draw step")
    void doesNotTriggerOnOwnDrawStep() {
        addReady(player1, new TheTheoristJaceBeleren()).setCounterCount(CounterType.LOYALTY, 4);
        int handBefore = gd.playerHands.get(player1.getId()).size();

        advanceToDraw(player1);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(handBefore + 1);
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("+1 creates a 1/1 blue Illusion creature token")
    void plusOneCreatesIllusion() {
        Permanent jace = addReadyJace(4);

        harness.activateAbility(player1, 0, 0, null, null);
        harness.passBothPriorities();

        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(5);
        List<Permanent> illusions = gd.playerBattlefields.get(player1.getId()).stream()
                .filter(p -> gqs.hasEffectiveSubtype(gd, p, CardSubtype.ILLUSION))
                .toList();
        assertThat(illusions).hasSize(1);
        assertThat(gqs.getEffectivePower(gd, illusions.getFirst())).isEqualTo(1);
        assertThat(gqs.getEffectiveToughness(gd, illusions.getFirst())).isEqualTo(1);
    }

    @Test
    @DisplayName("−2 returns an opponent's artifact to its owner's hand")
    void minusTwoBouncesArtifact() {
        Permanent jace = addReadyJace(4);
        Permanent millstone = addReady(player2, new Millstone());

        harness.activateAbilityWithMultiTargets(player1, 0, 1, List.of(millstone.getId()));
        harness.passBothPriorities();

        assertThat(jace.getCounterCount(CounterType.LOYALTY)).isEqualTo(2);
        assertThat(gd.playerBattlefields.get(player2.getId())).doesNotContain(millstone);
        assertThat(gd.playerHands.get(player2.getId())).contains(millstone.getCard());
    }

    @Test
    @DisplayName("−2 can target at most one permanent per opponent")
    void minusTwoAtMostOnePerOpponent() {
        addReadyJace(4);
        Permanent bears = addReady(player2, new GrizzlyBears());
        Permanent millstone = addReady(player2, new Millstone());

        assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                player1, 0, 1, List.of(bears.getId(), millstone.getId())))
                .isInstanceOf(IllegalStateException.class);

        harness.activateAbilityWithMultiTargets(player1, 0, 1, List.of(bears.getId()));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).contains(bears.getCard());
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(millstone);
    }

    @Test
    @DisplayName("−2 cannot target lands or permanents its controller controls")
    void minusTwoRejectsLandsAndOwnPermanents() {
        addReadyJace(4);
        Permanent land = addReady(player2, new Island());
        Permanent ownCreature = addReady(player1, new GrizzlyBears());

        for (Permanent illegal : List.of(land, ownCreature)) {
            assertThatThrownBy(() -> harness.activateAbilityWithMultiTargets(
                    player1, 0, 1, List.of(illegal.getId())))
                    .isInstanceOf(IllegalStateException.class);
        }
    }

    @Test
    @DisplayName("−6 draws three cards, then puts X +1/+1 counters on each own creature where X is hand size")
    void minusSixDrawsThenPutsCounters() {
        addReadyJace(6);
        Permanent ownBears = addReady(player1, new GrizzlyBears());
        Permanent opposingBears = addReady(player2, new GrizzlyBears());
        harness.setHand(player1, List.of(new Island()));

        harness.activateAbility(player1, 0, 2, null, null);
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(4);
        assertThat(ownBears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(4);
        assertThat(opposingBears.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
    }

    private void advanceToDraw(Player activePlayer) {
        harness.forceActivePlayer(activePlayer);
        gd.turnNumber = 2;
        harness.forceStep(TurnStep.UPKEEP);
        harness.clearPriorityPassed();
        harness.passUntil(activePlayer, TurnStep.DRAW);
    }

    private Permanent addReadyJace(int loyalty) {
        Permanent jace = addReady(player1, new TheTheoristJaceBeleren());
        jace.setCounterCount(CounterType.LOYALTY, loyalty);
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        return jace;
    }

    private Permanent addReady(Player player, Card card) {
        Permanent permanent = harness.addToBattlefieldAndReturn(player, card);
        permanent.setSummoningSick(false);
        return permanent;
    }
}
