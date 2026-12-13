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
        Permanent sentry = harness.addToBattlefieldAndReturn(player1, new AfterthoughtSentry());
        sentry.setSummoningSick(false);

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
        Permanent sentry = harness.addToBattlefieldAndReturn(player1, new AfterthoughtSentry());
        sentry.setSummoningSick(false);

        declareAttackers(List.of(0));
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        harness.assertInGraveyard(player2, "Grizzly Bears");
    }
}
