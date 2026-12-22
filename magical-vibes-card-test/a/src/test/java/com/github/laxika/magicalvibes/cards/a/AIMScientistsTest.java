package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LightningStrike;
import com.github.laxika.magicalvibes.cards.s.StinkweedImp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({AIMScientists.class, ActOfAggression.class, Forest.class, GrizzlyBears.class, LightningStrike.class,
        StinkweedImp.class})
class AIMScientistsTest extends BaseCardTest {

    @Test
    @DisplayName("Enters and connives, putting a counter on it after a nonland discard")
    void entersAndConnivesWithNonlandDiscard() {
        harness.setHand(player1, List.of(new AIMScientists(), new Forest()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        Permanent scientists = findPermanent(player1, "A.I.M. Scientists");
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        discardByName("Grizzly Bears");

        assertThat(scientists.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Forest");
    }

    @Test
    @DisplayName("Does not put a counter on it after a land discard")
    void entersAndConnivesWithLandDiscard() {
        harness.setHand(player1, List.of(new AIMScientists(), new GrizzlyBears()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();

        Permanent scientists = findPermanent(player1, "A.I.M. Scientists");
        discardByName("Forest");

        assertThat(scientists.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isZero();
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Grizzly Bears");
    }

    @Test
    @DisplayName("Basic landcycling discards the card and offers only basic lands")
    void basicLandcyclingSearchesForBasicLand() {
        harness.setHand(player1, List.of(new AIMScientists()));
        harness.setLibrary(player1, List.of(new Forest(), new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "A.I.M. Scientists");
        PendingInteraction.LibrarySearch search = gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class);
        assertThat(search.params().cards()).singleElement()
                .satisfies(card -> assertThat(card.hasType(CardType.LAND)).isTrue())
                .satisfies(card -> assertThat(card.getSupertypes()).contains(CardSupertype.BASIC));

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        harness.assertInHand(player1, "Forest");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Connive discards the drawn card when the hand was empty")
    void connivesWithNoOtherCardsInHand() {
        harness.setHand(player1, List.of(new AIMScientists()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);

        harness.castCreature(player1, 0);
        resolveAllTriggers();
        discardByName("Grizzly Bears");

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(findPermanent(player1, "A.I.M. Scientists")
                .getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Basic landcycling may fail to find even when a basic land is available")
    void basicLandcyclingMayFailToFind() {
        harness.setHand(player1, List.of(new AIMScientists()));
        harness.setLibrary(player1, List.of(new Forest()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.assertInGraveyard(player1, "A.I.M. Scientists");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        harness.passBothPriorities();

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(-1));

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName).containsExactly("Forest");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Basic landcycling finishes without drawing when no basic land is present")
    void basicLandcyclingWithNoBasicLand() {
        harness.setHand(player1, List.of(new AIMScientists()));
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.activateHandAbility(player1, 0, null);
        harness.passBothPriorities();

        harness.assertInGraveyard(player1, "A.I.M. Scientists");
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).extracting(Card::getName).containsExactly("Grizzly Bears");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Still connives for its controller after dying in response to the trigger")
    void connivesAfterDyingInResponse() {
        castScientistsWithTriggerOnStack(new Forest());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        Permanent scientists = findPermanent(player1, "A.I.M. Scientists");
        harness.setHand(player2, List.of(new LightningStrike()));
        harness.addMana(player2, ManaColor.RED, 2);

        harness.castAndResolveInstant(player2, 0, scientists.getId());
        harness.assertInGraveyard(player1, "A.I.M. Scientists");
        resolveAllTriggers();
        discardByName("Grizzly Bears");

        harness.assertInGraveyard(player1, "Grizzly Bears");
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Forest");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The player who last controlled it connives when it was stolen and died before the trigger resolves")
    void lastControllerConnivesAfterItWasStolenAndDied() {
        castScientistsWithTriggerOnStack(new Forest());
        harness.setLibrary(player1, List.of(new GrizzlyBears()));
        harness.setLibrary(player2, List.of(new GrizzlyBears()));
        Permanent scientists = findPermanent(player1, "A.I.M. Scientists");
        harness.setHand(player2, List.of(new ActOfAggression(), new LightningStrike()));
        harness.addMana(player2, ManaColor.RED, 7);

        harness.castAndResolveInstant(player2, 0, scientists.getId());
        assertThat(gd.playerBattlefields.get(player2.getId())).contains(scientists);
        harness.castAndResolveInstant(player2, 0, scientists.getId());
        harness.assertInGraveyard(player1, "A.I.M. Scientists");
        resolveAllTriggers();

        assertThat(gd.playerDecks.get(player1.getId())).hasSize(1);
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        PendingInteraction.DiscardChoice discard =
                gd.interaction.activeInteraction(PendingInteraction.DiscardChoice.class);
        assertThat(discard).isNotNull();
        assertThat(discard.playerId()).isEqualTo(player2.getId());
        harness.handleCardChosen(player2, 0);

        harness.assertInGraveyard(player2, "Grizzly Bears");
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Forest");
    }

    @Test
    @DisplayName("Dredging instead of connive's draw finishes before the discard, which can discard the dredged card")
    void dredgeReplacesConniveDrawBeforeDiscard() {
        castScientistsWithTriggerOnStack(new Forest());
        Permanent scientists = findPermanent(player1, "A.I.M. Scientists");
        harness.setGraveyard(player1, List.of(new StinkweedImp()));
        harness.setLibrary(player1,
                List.of(new Forest(), new Forest(), new Forest(), new Forest(), new Forest()));

        resolveAllTriggers();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.GraveyardChoice.class);
        harness.handleGraveyardCardChosen(player1, 0);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.DiscardChoice.class);
        discardByName("Stinkweed Imp");

        harness.assertInGraveyard(player1, "Stinkweed Imp");
        assertThat(gd.playerHands.get(player1.getId())).extracting(Card::getName).containsExactly("Forest");
        assertThat(scientists.getCounterCount(CounterType.PLUS_ONE_PLUS_ONE)).isEqualTo(1);
    }

    /** Casts and resolves A.I.M. Scientists with {@code otherCard} left in hand and its enters trigger on the stack. */
    private void castScientistsWithTriggerOnStack(Card otherCard) {
        harness.setHand(player1, List.of(new AIMScientists(), otherCard));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.castCreature(player1, 0);
        harness.passBothPriorities();
        assertThat(gd.stack).hasSize(1);
    }

    private void discardByName(String cardName) {
        List<Card> hand = gd.playerHands.get(player1.getId());
        int index = -1;
        for (int i = 0; i < hand.size(); i++) {
            if (hand.get(i).getName().equals(cardName)) {
                index = i;
                break;
            }
        }
        assertThat(index).as("card '%s' is in hand", cardName).isGreaterThanOrEqualTo(0);
        harness.handleCardChosen(player1, index);
    }
}
