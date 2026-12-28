package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.c.ContactOtherPlane;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({FaridehDevilsChosen.class, ContactOtherPlane.class, GrizzlyBears.class})
class FaridehDevilsChosenTest extends BaseCardTest {

    @Test
    void rollingNineGrantsKeywordsButDoesNotDraw() {
        harness.forceDieRolls(9);
        Card libraryCard = new GrizzlyBears();
        Permanent farideh = prepare(libraryCard);

        castRollSpell();

        assertThat(gqs.hasKeyword(gd, farideh, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, farideh, Keyword.MENACE)).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(libraryCard);
    }

    @Test
    void rollingTenOrHigherAlsoDrawsACard() {
        harness.forceDieRolls(10);
        Card libraryCard = new GrizzlyBears();
        Permanent farideh = prepare(libraryCard);

        castRollSpell();

        assertThat(gqs.hasKeyword(gd, farideh, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, farideh, Keyword.MENACE)).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).hasSize(3).contains(libraryCard);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    void grantedKeywordsWearOffAtEndOfTurn() {
        harness.forceDieRolls(9);
        Permanent farideh = prepare(new GrizzlyBears());

        castRollSpell();

        assertThat(gqs.hasKeyword(gd, farideh, Keyword.FLYING)).isTrue();
        assertThat(gqs.hasKeyword(gd, farideh, Keyword.MENACE)).isTrue();

        harness.forceStep(TurnStep.END_STEP);
        harness.clearPriorityPassed();
        harness.passBothPriorities();

        assertThat(gqs.hasKeyword(gd, farideh, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, farideh, Keyword.MENACE)).isFalse();
    }

    @Test
    void opponentsRollDoesNotTriggerFarideh() {
        harness.forceDieRolls(10);
        Card libraryCard = new GrizzlyBears();
        prepare(libraryCard);
        Permanent opposingFarideh = harness.addToBattlefieldAndReturn(player2, new FaridehDevilsChosen());
        harness.setHand(player2, List.of());
        Card opposingLibraryCard = new GrizzlyBears();
        harness.setLibrary(player2, List.of(opposingLibraryCard));

        castRollSpell();

        assertThat(gqs.hasKeyword(gd, opposingFarideh, Keyword.FLYING)).isFalse();
        assertThat(gqs.hasKeyword(gd, opposingFarideh, Keyword.MENACE)).isFalse();
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(opposingLibraryCard);
    }

    @Test
    void stillDrawsWhenFaridehLeavesBeforeTriggerResolves() {
        harness.forceDieRolls(10);
        Card libraryCard = new GrizzlyBears();
        Permanent farideh = prepare(libraryCard);
        harness.castAndResolveInstant(player1, 0);
        gs.handleInteractionAnswer(gd, player1,
                new InteractionAnswer.ScryOrder(List.of(0, 1), List.of()));
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(gd.stack).hasSize(1);
        gd.playerBattlefields.get(player1.getId()).remove(farideh);
        gd.playerGraveyards.get(player1.getId()).add(farideh.getCard());

        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(3).contains(libraryCard);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }
    private Permanent prepare(Card libraryCard) {
        Permanent farideh = harness.addToBattlefieldAndReturn(player1, new FaridehDevilsChosen());
        harness.setLibrary(player1, List.of(new GrizzlyBears(), new GrizzlyBears(), libraryCard));
        harness.setHand(player1, List.of(new ContactOtherPlane()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        return farideh;
    }

    private void castRollSpell() {
        harness.castAndResolveInstant(player1, 0);
        if (gd.interaction.activeInteraction(PendingInteraction.Scry.class) != null) {
            gs.handleInteractionAnswer(gd, player1,
                    new InteractionAnswer.ScryOrder(List.of(0, 1), List.of()));
        }
        harness.passBothPriorities();
    }
}
