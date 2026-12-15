package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.HillGiant;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LifeHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({EnlightenedConfidant.class, EnhancedSurveillance.class, GrizzlyBears.class, HillGiant.class})
class EnlightenedConfidantTest extends BaseCardTest {

    @Test
    @DisplayName("Puts a surveilled card with mana value at most the life gained into your hand")
    void returnsCheapSurveilledCardToHand() {
        Card bears = new GrizzlyBears();
        setUp(bears, 2);

        resolveEndStepTrigger();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).contains(bears);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(bears);
    }

    @Test
    @DisplayName("Leaves a surveilled card with mana value above the life gained in the graveyard")
    void leavesExpensiveSurveilledCardInGraveyard() {
        Card giant = new HillGiant();
        setUp(giant, 2);

        resolveEndStepTrigger();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(giant);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(giant);
    }

    @Test
    @DisplayName("A card kept on top of the library is not put into your hand")
    void keptOnTopStaysInLibrary() {
        Card bears = new GrizzlyBears();
        setUp(bears, 5);

        resolveEndStepTrigger();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(bears);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(bears);
    }

    @Test
    @DisplayName("With a bigger surveil, puts each card put into the graveyard with low enough mana value into your hand")
    void biggerSurveilReturnsEachQualifyingCard() {
        harness.addToBattlefield(player1, new EnhancedSurveillance());
        Card bears = new GrizzlyBears();
        Card giant = new HillGiant();
        Card kept = new GrizzlyBears();
        setUp(bears, 2);
        harness.setLibrary(player1, List.of(bears, giant, kept));

        resolveEndStepTrigger();
        harness.handleMayAbilityChosen(player1, true);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(2), List.of(0, 1)));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(bears);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(giant);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(kept);
    }

    @Test
    @DisplayName("Does not trigger if you gained no life this turn")
    void noTriggerWithoutLifeGain() {
        Card bears = new GrizzlyBears();
        setUp(bears, 0);

        resolveEndStepTrigger();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(bears);
    }

    @Test
    @DisplayName("Does not trigger on an opponent's end step")
    void noTriggerOnOpponentsEndStep() {
        Card bears = new GrizzlyBears();
        setUp(bears, 2);

        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passUntil(player2, TurnStep.END_STEP);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerDecks.get(player1.getId()).getFirst()).isSameAs(bears);
    }

    private void setUp(Card topCard, int lifeGained) {
        harness.addToBattlefield(player1, new EnlightenedConfidant());
        harness.setHand(player1, List.of());
        harness.setLibrary(player1, List.of(topCard, new GrizzlyBears()));
        if (lifeGained > 0) {
            LifeHistoryFixtures.gainedLife(gd, player1.getId(), lifeGained);
        }
    }

    private void resolveEndStepTrigger() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.POSTCOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.passBothPriorities();
        harness.passBothPriorities();
    }
}
