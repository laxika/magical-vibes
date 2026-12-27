package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.g.GiantWarthog;
import com.github.laxika.magicalvibes.cards.m.MentalNote;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({GiantWarthog.class, HuntingGrounds.class, MentalNote.class})
class HuntingGroundsTest extends BaseCardTest {

    @Test
    @DisplayName("Threshold lets controller put creature from hand onto battlefield when opponent casts spell")
    void thresholdLetsControllerPutCreatureFromHandOntoBattlefieldWhenOpponentCastsSpell() {
        harness.setGraveyard(player1, graveyardWithCards(7));
        harness.addToBattlefield(player1, new HuntingGrounds());
        harness.setHand(player1, List.of(new GiantWarthog()));
        castOpponentSpell(new GiantWarthog(), "{5}{G}");
        harness.passBothPriorities();

        PendingInteraction.MayAbilityChoice mayChoice =
                gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class);
        assertThat(mayChoice).isNotNull();
        assertThat(mayChoice.playerId()).isEqualTo(player1.getId());
        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.HandCardPick handChoice =
                gd.interaction.activeInteraction(PendingInteraction.HandCardPick.class);
        assertThat(handChoice).isNotNull();
        assertThat(handChoice.validIndices()).containsExactly(0);
        harness.handleCardChosen(player1, 0);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Giant Warthog");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    void thresholdAbilityIsInactiveBelowSevenCards() {
        harness.setGraveyard(player1, graveyardWithCards(6));
        harness.addToBattlefield(player1, new HuntingGrounds());
        harness.setHand(player1, List.of(new GiantWarthog()));
        castOpponentSpell(new GiantWarthog(), "{5}{G}");

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
        harness.assertNotOnBattlefield(player1, "Giant Warthog");
        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
    }

    @Test
    void decliningMayChoiceLeavesCreatureInHand() {
        harness.setGraveyard(player1, graveyardWithCards(7));
        harness.addToBattlefield(player1, new HuntingGrounds());
        Card creature = new GiantWarthog();
        harness.setHand(player1, List.of(creature));
        castOpponentSpell(new GiantWarthog(), "{5}{G}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        harness.assertNotOnBattlefield(player1, "Giant Warthog");
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(creature);
    }

    @Test
    void thresholdAbilityTriggersForNoncreatureOpponentSpell() {
        harness.setGraveyard(player1, graveyardWithCards(7));
        harness.addToBattlefield(player1, new HuntingGrounds());
        harness.setHand(player1, List.of(new GiantWarthog()));
        castOpponentSpell(new MentalNote(), "{U}");
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNotNull();
        harness.handleMayAbilityChosen(player1, false);
        resolveAllTriggers();

        assertThat(gd.playerHands.get(player1.getId())).hasSize(1);
        harness.assertNotOnBattlefield(player1, "Giant Warthog");
    }

    @Test
    @DisplayName("May choice offers only creature cards from hand")
    void mayChoiceOffersOnlyCreatureCardsFromHand() {
        harness.setGraveyard(player1, graveyardWithCards(7));
        harness.addToBattlefield(player1, new HuntingGrounds());
        Card noncreature = new MentalNote();
        Card creature = new GiantWarthog();
        harness.setHand(player1, List.of(noncreature, creature));
        castOpponentSpell(new GiantWarthog(), "{5}{G}");
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);
        PendingInteraction.HandCardPick handChoice =
                gd.interaction.activeInteraction(PendingInteraction.HandCardPick.class);
        assertThat(handChoice).isNotNull();
        assertThat(handChoice.validIndices()).containsExactly(1);
        harness.handleCardChosen(player1, 1);
        resolveAllTriggers();

        harness.assertOnBattlefield(player1, "Giant Warthog");
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(noncreature);
    }

    private void castOpponentSpell(Card spell, String manaCost) {
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castFromHand(player2, spell, manaCost);
    }

    private List<Card> graveyardWithCards(int count) {
        return java.util.stream.IntStream.range(0, count)
                .mapToObj(ignored -> (Card) new GiantWarthog())
                .toList();
    }

    @Test
    void onlyCreatureCardsAreEligibleFromHand() {
        addHuntingGroundsForJudReview(7);
        harness.setHand(player1, List.of(new MentalNote()));
        castOpponentCreatureSpellForJudReview();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertNotOnBattlefield(player1, "Mental Note");
        harness.assertInHand(player1, "Mental Note");
    }

    @Test
    void controllerCastingSpellDoesNotTriggerAbility() {
        addHuntingGroundsForJudReview(7);
        harness.castFromHand(player1, new GiantWarthog(), "{5}{G}");

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class)).isNull();
    }

    @Test
    @DisplayName("Triggered ability still resolves after threshold is lost")
    void triggeredAbilityStillResolvesAfterThresholdIsLost() {
        addHuntingGroundsForJudReview(7);
        harness.setHand(player1, List.of(new GiantWarthog()));
        castOpponentCreatureSpellForJudReview();
        harness.setGraveyard(player1, graveyardWithCards(6));
        harness.passBothPriorities();

        harness.handleMayAbilityChosen(player1, true);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.HandCardPick.class);
        harness.handleCardChosen(player1, 0);

        harness.assertOnBattlefield(player1, "Giant Warthog");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    private void addHuntingGroundsForJudReview(int graveyardSize) {
        harness.setGraveyard(player1, graveyardWithCards(graveyardSize));
        harness.addToBattlefield(player1, new HuntingGrounds());
    }

    private void castOpponentCreatureSpellForJudReview() {
        castOpponentSpell(new GiantWarthog(), "{5}{G}");
    }

    @Test
    void opponentsGraveyardDoesNotProvideThreshold() {
        addHuntingGroundsForJudReview(6);
        harness.setGraveyard(player2, graveyardWithCards(7));
        harness.setHand(player1, List.of(new GiantWarthog()));
        castOpponentCreatureSpellForJudReview();

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInHand(player1, "Giant Warthog");
        harness.assertNotOnBattlefield(player1, "Giant Warthog");
    }

    @Test
    void acceptingWithEmptyHandResolvesWithoutCardChoice() {
        addHuntingGroundsForJudReview(7);
        harness.setHand(player1, List.of());
        castOpponentCreatureSpellForJudReview();
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertNotOnBattlefield(player1, "Giant Warthog");
        harness.assertNotOnBattlefield(player2, "Giant Warthog");
        harness.passBothPriorities();
        harness.assertOnBattlefield(player2, "Giant Warthog");
    }
}
