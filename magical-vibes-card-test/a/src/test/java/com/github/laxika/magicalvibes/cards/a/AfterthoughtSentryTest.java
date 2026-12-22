package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AfterthoughtSentry.class, GrizzlyBears.class})
class AfterthoughtSentryTest extends BaseCardTest {

    @Test
    @DisplayName("{2} gives it flying until end of turn")
    void activatedAbilityGrantsFlyingUntilEndOfTurn() {
        Permanent sentry = harness.addToBattlefieldAndReturn(player1, new AfterthoughtSentry());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, sentry, Keyword.FLYING)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, sentry, Keyword.FLYING)).isFalse();
    }

    @Test
    @DisplayName("Attacking exiles the chosen card from an opponent's graveyard")
    void attackExilesTargetCardFromGraveyard() {
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player2, new ArrayList<>(List.of(bears)));
        addCreatureReady(player1, new AfterthoughtSentry());

        declareAttackers(List.of(0));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MultiGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
        harness.passBothPriorities();

        harness.assertNotInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).contains(bears);
    }

    @Test
    @DisplayName("Attacking may choose no card to exile")
    void attackCanChooseNoTarget() {
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player2, new ArrayList<>(List.of(bears)));
        addCreatureReady(player1, new AfterthoughtSentry());

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
    }

    @Test
    @DisplayName("Attacking can exile a card from its controller's own graveyard and leaves the other cards alone")
    void attackExilesTargetCardFromOwnGraveyard() {
        Card ownBears = new GrizzlyBears();
        Card opponentBears = new GrizzlyBears();
        harness.setGraveyard(player1, new ArrayList<>(List.of(ownBears)));
        harness.setGraveyard(player2, new ArrayList<>(List.of(opponentBears)));
        addCreatureReady(player1, new AfterthoughtSentry());

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(ownBears.getId()));
        harness.passBothPriorities();

        harness.assertNotInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(ownBears);
        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("Attacking with every graveyard empty still puts the ability on the stack without a target")
    void attackWithEmptyGraveyardsStillTriggers() {
        addCreatureReady(player1, new AfterthoughtSentry());

        declareAttackers(List.of(0));

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).hasSize(1);
        resolveAllTriggers();
        assertThat(gd.stack).isEmpty();
    }

    @Test
    @DisplayName("A targeted card that left the graveyard before resolution isn't exiled")
    void targetThatLeftGraveyardIsNotExiled() {
        Card bears = new GrizzlyBears();
        harness.setGraveyard(player2, new ArrayList<>(List.of(bears)));
        addCreatureReady(player1, new AfterthoughtSentry());

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of(bears.getId()));
        harness.setGraveyard(player2, new ArrayList<>());
        harness.setHand(player2, new ArrayList<>(List.of(bears)));
        resolveAllTriggers();

        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        assertThat(gd.playerHands.get(player2.getId())).contains(bears);
    }

    @Test
    @DisplayName("{2} gives flying only to the Sentry whose ability was activated")
    void activatedAbilityAffectsOnlyItsSource() {
        Permanent activated = harness.addToBattlefieldAndReturn(player1, new AfterthoughtSentry());
        Permanent other = harness.addToBattlefieldAndReturn(player1, new AfterthoughtSentry());
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateAbility(player1, 0, null, null);
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, activated, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, other, Keyword.FLYING)).isFalse();
    }
}
