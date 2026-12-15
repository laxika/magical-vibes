package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures;
import com.github.laxika.magicalvibes.cards.d.Doomskar;
import com.github.laxika.magicalvibes.cards.s.ScornEffigy;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BloodlineRecollectorAncestralCraving.class, Doomskar.class, ScornEffigy.class})
class BloodlineRecollectorAncestralCravingTest extends BaseCardTest {

    @Test
    @DisplayName("Becomes prepared at the end step when three creatures died this turn")
    void preparedAfterThreeDeaths() {
        Permanent recollector = harness.addToBattlefieldAndReturn(player1, new BloodlineRecollectorAncestralCraving());
        TurnHistoryFixtures.creaturesDied(gd, player2.getId(), 3);

        advanceToEndStepAndResolve();

        assertThat(recollector.isPrepared()).isTrue();
        assertThat(recollector.getPreparedSpellCardId()).isNotNull();
    }

    @Test
    @DisplayName("Counts creatures that died from a board wipe, including both players' creatures")
    void countsBoardWipeDeaths() {
        harness.addToBattlefield(player1, new ScornEffigy());
        harness.addToBattlefield(player2, new ScornEffigy());
        harness.addToBattlefield(player2, new ScornEffigy());
        harness.setHand(player1, List.of(new Doomskar()));
        harness.addMana(player1, ManaColor.WHITE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castAndResolveSorcery(player1, 0, 0);
        Permanent recollector = harness.addToBattlefieldAndReturn(player1, new BloodlineRecollectorAncestralCraving());

        advanceToEndStepAndResolve();

        assertThat(recollector.isPrepared()).isTrue();
    }

    @Test
    @DisplayName("Does not become prepared when fewer than three creatures died this turn")
    void notPreparedWithTwoDeaths() {
        Permanent recollector = harness.addToBattlefieldAndReturn(player1, new BloodlineRecollectorAncestralCraving());
        TurnHistoryFixtures.creaturesDied(gd, player2.getId(), 2);

        advanceToEndStep();

        assertThat(gd.stack).isEmpty();
        assertThat(recollector.isPrepared()).isFalse();
    }

    @Test
    @DisplayName("Triggers at an opponent's end step too")
    void triggersOnOpponentsEndStep() {
        Permanent recollector = harness.addToBattlefieldAndReturn(player1, new BloodlineRecollectorAncestralCraving());
        TurnHistoryFixtures.creaturesDied(gd, player1.getId(), 3);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.passBothPriorities();

        assertThat(recollector.isPrepared()).isTrue();
    }

    @Test
    @DisplayName("Ancestral Craving makes target player draw three cards and lose 3 life, and unprepares the Recollector")
    void ancestralCravingDrawsAndLosesLife() {
        Permanent recollector = harness.addToBattlefieldAndReturn(player1, new BloodlineRecollectorAncestralCraving());
        TurnHistoryFixtures.creaturesDied(gd, player2.getId(), 3);
        advanceToEndStepAndResolve();

        harness.setLibrary(player2, List.of(new ScornEffigy(), new ScornEffigy(), new ScornEffigy(), new ScornEffigy()));
        harness.setHand(player2, List.of());
        int life = gd.playerLifeTotals.get(player2.getId());

        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.castFromExile(player1, recollector.getPreparedSpellCardId(), player2.getId());
        assertThat(recollector.isPrepared()).isFalse();
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player2.getId())).hasSize(3);
        assertThat(gd.playerLifeTotals.get(player2.getId())).isEqualTo(life - 3);
    }

    private void advanceToEndStep() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
    }

    private void advanceToEndStepAndResolve() {
        advanceToEndStep();
        harness.passBothPriorities();
    }
}
