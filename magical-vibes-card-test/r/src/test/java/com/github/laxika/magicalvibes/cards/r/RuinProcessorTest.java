package com.github.laxika.magicalvibes.cards.r;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.c.CoralhelmGuide;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({RuinProcessor.class, CoralhelmGuide.class})
class RuinProcessorTest extends BaseCardTest {

    @Test
    @DisplayName("Puts a card an opponent owns from exile into its owner's graveyard and gains 5 life")
    void putsAnOpponentOwnedExiledCardIntoItsOwnersGraveyardAndGainsLife() {
        CoralhelmGuide exiledCard = new CoralhelmGuide();
        harness.setExile(player2, List.of(exiledCard));
        castRuinProcessor();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.OpponentOwnedExiledCardToGraveyardChoice.class);
        harness.handleMultipleCardsChosen(player1, List.of(exiledCard.getId()));

        harness.assertNotOnBattlefield(player1, "Ruin Processor");
        harness.assertInGraveyard(player2, "Coralhelm Guide");
        assertThat(gd.findExiledCard(exiledCard.getId())).isNull();
        harness.assertLife(player1, 25);

        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Ruin Processor");
    }

    @Test
    @DisplayName("Declining puts no card into a graveyard and gains no life")
    void mayDeclineAndDoesNotGainLife() {
        CoralhelmGuide exiledCard = new CoralhelmGuide();
        harness.setExile(player2, List.of(exiledCard));
        castRuinProcessor();

        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.findExiledCard(exiledCard.getId())).isNotNull();
        harness.assertLife(player1, 20);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Ruin Processor");
    }

    @Test
    @DisplayName("Offers no card its controller owns")
    void doesNotPromptForCardsOwnedByTheController() {
        harness.setExile(player1, List.of(new CoralhelmGuide()));
        castRuinProcessor();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertLife(player1, 20);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Ruin Processor");
    }

    @Test
    @DisplayName("Gains no life when no card is in exile")
    void doesNotGainLifeWhenExileIsEmpty() {
        castRuinProcessor();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertLife(player1, 20);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Ruin Processor");
    }

    @Test
    @DisplayName("Entering without being cast neither processes nor gains life")
    void enteringWithoutBeingCastDoesNotProcessOrGainLife() {
        CoralhelmGuide exiledCard = new CoralhelmGuide();
        harness.setExile(player2, List.of(exiledCard));

        harness.enterBattlefieldAndReturn(player1, new RuinProcessor());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.findExiledCard(exiledCard.getId())).isNotNull();
        harness.assertLife(player1, 20);
        harness.assertOnBattlefield(player1, "Ruin Processor");
    }

    @Test
    @DisplayName("Puts only the chosen card into its owner's graveyard")
    void processesOnlyTheChosenCardWhenSeveralAreExiled() {
        CoralhelmGuide chosenCard = new CoralhelmGuide();
        CoralhelmGuide otherCard = new CoralhelmGuide();
        harness.setExile(player2, List.of(chosenCard, otherCard));
        castRuinProcessor();

        harness.handleMultipleCardsChosen(player1, List.of(chosenCard.getId()));

        assertThat(gd.findExiledCard(chosenCard.getId())).isNull();
        assertThat(gd.findExiledCard(otherCard.getId())).isNotNull();
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(chosenCard).doesNotContain(otherCard);
        harness.assertLife(player1, 25);
        harness.assertLife(player2, 20);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Ruin Processor");
    }

    @Test
    @DisplayName("Can put a face-down exiled card an opponent owns into its owner's graveyard")
    void canProcessASingleOpponentOwnedFaceDownExiledCard() {
        CoralhelmGuide exiledCard = new CoralhelmGuide();
        harness.inMutationScope(() -> gd.addToExile(player2.getId(), exiledCard, null, true));
        castRuinProcessor();

        assertThat(gd.interaction.activeInteraction()).isNotNull();
        harness.handleMultipleCardsChosen(player1, List.of(exiledCard.getId()));

        assertThat(gd.findExiledCard(exiledCard.getId())).isNull();
        harness.assertInGraveyard(player2, "Coralhelm Guide");
        harness.assertLife(player1, 25);
        harness.passBothPriorities();
        harness.assertOnBattlefield(player1, "Ruin Processor");
    }

    @Test
    @DisplayName("The prompt doesn't show a card exiled face down to a player who may not look at it (CR 406.3)")
    void promptHidesAFaceDownCard() {
        CoralhelmGuide hidden = new CoralhelmGuide();
        harness.inMutationScope(() -> gd.addToExile(player2.getId(), hidden, null, true));
        harness.clearMessages();

        castRuinProcessor();

        assertThat(gd.interaction.activeInteraction())
                .isInstanceOf(PendingInteraction.OpponentOwnedExiledCardToGraveyardChoice.class);
        assertThat(harness.getConn1().getMessagesContaining("Coralhelm Guide")).isEmpty();
    }

    @Test
    @DisplayName("Cards exiled face down together are offered as one pile, and a card of it moves at random")
    void offersAFaceDownPileAsOnePick() {
        CoralhelmGuide first = new CoralhelmGuide();
        CoralhelmGuide second = new CoralhelmGuide();
        harness.inMutationScope(() -> {
            gd.addToExile(player2.getId(), first, null, true);
            gd.addToExile(player2.getId(), second, null, true);
        });
        castRuinProcessor();

        var choice = (PendingInteraction.OpponentOwnedExiledCardToGraveyardChoice) gd.interaction.activeInteraction();
        assertThat(choice.validCardIds()).containsExactly(first.getId());
        harness.handleMultipleCardsChosen(player1, List.of(first.getId()));

        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(1).containsAnyOf(first, second);
        harness.assertLife(player1, 25);
    }

    private void castRuinProcessor() {
        harness.castFromHand(player1, new RuinProcessor(), "{7}");
        harness.passBothPriorities();
    }
}
