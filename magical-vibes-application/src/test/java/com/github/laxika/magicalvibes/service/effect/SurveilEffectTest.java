package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.cards.e.EnhancedSurveillance;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.GainedLifeThisTurn;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.LifeHistoryFixtures;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * {@link SurveilEffect} as a step of its resolution: "for each card you put on top of your library" after it reads the
 * {@link StepKind#PUT_INTO_LIBRARY} step it records (CR 701.25a).
 */
@CardUsed({GrizzlyBears.class, Forest.class, EnhancedSurveillance.class})
class SurveilEffectTest extends BaseCardTest {

    /** Grizzly Bears with "{0}: Surveil {count}, then draw a card for each card you put on top of your library." */
    private Permanent bearsSurveilling(int count) {
        Card bears = new GrizzlyBears();
        bears.addActivatedAbility(new ActivatedAbility(false, "{0}", List.of(new SurveilEffect(count),
                new DrawCardEffect(new AmountThisWay(StepKind.PUT_INTO_LIBRARY))),
                "{0}: Surveil, then draw a card for each card put on top."));
        Permanent permanent = addCreatureReady(player1, bears);
        harness.setHand(player1, List.of());
        return permanent;
    }

    @Test
    @DisplayName("Surveil 2 counts only the cards kept on top")
    void surveilTwoCountsTheCardsKeptOnTop() {
        Permanent bears = bearsSurveilling(2);
        Card kept = new Forest();
        Card rejected = new Forest();
        harness.setLibrary(player1, List.of(kept, rejected, new Forest()));

        harness.activateAbilityOfPermanent(player1, bears, 0, null, null);
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class)).isNotNull();
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0), List.of(1)));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(rejected);
    }

    @Test
    @DisplayName("Surveil 1 that leaves the card on top counts it")
    void surveilOneLeftOnTopCountsTheCard() {
        Permanent bears = bearsSurveilling(1);
        Card top = new Forest();
        harness.setLibrary(player1, List.of(top, new Forest()));

        harness.activateAbilityOfPermanent(player1, bears, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(top);
    }

    @Test
    @DisplayName("Surveil 1 that puts the card into the graveyard counts nothing")
    void surveilOneIntoGraveyardCountsNothing() {
        Permanent bears = bearsSurveilling(1);
        Card top = new Forest();
        harness.setLibrary(player1, List.of(top, new Forest()));

        harness.activateAbilityOfPermanent(player1, bears, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(top);
    }

    @Test
    @DisplayName("Surveil with an empty library counts nothing")
    void surveilWithEmptyLibraryCountsNothing() {
        Permanent bears = bearsSurveilling(2);
        harness.setLibrary(player1, List.of());

        harness.activateAbilityOfPermanent(player1, bears, 0, null, null);
        harness.passBothPriorities();

        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A conditional surveil looks at additional cards and then goes on to the next step")
    void conditionalSurveilWithAdditionalCardsGoesOnToTheNextStep() {
        Card bears = new GrizzlyBears();
        bears.addActivatedAbility(new ActivatedAbility(false, "{0}", List.of(
                new ConditionalEffect(new GainedLifeThisTurn(), new SurveilEffect(1)),
                new DrawCardEffect(new AmountThisWay(StepKind.PUT_INTO_LIBRARY))),
                "{0}: If you gained life this turn, surveil 1, then draw a card for each card put on top."));
        Permanent permanent = addCreatureReady(player1, bears);
        harness.addToBattlefield(player1, new EnhancedSurveillance());
        harness.setHand(player1, List.of());
        LifeHistoryFixtures.gainedLife(gd, player1.getId(), 1);
        Card kept = new Forest();
        Card first = new Forest();
        Card second = new Forest();
        harness.setLibrary(player1, List.of(kept, first, second, new Forest()));

        harness.activateAbilityOfPermanent(player1, permanent, 0, null, null);
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction(PendingInteraction.Scry.class).cards()).hasSize(3);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0), List.of(1, 2)));

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(kept);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(first, second);
        assertThat(gd.stack).isEmpty();
    }
}
