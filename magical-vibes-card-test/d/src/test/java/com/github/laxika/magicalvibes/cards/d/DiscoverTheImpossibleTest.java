package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.b.BrazenBorrower;
import com.github.laxika.magicalvibes.cards.f.FireIce;
import com.github.laxika.magicalvibes.cards.f.FlamescrollCelebrant;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.o.Opt;
import com.github.laxika.magicalvibes.cards.p.PlanarIncision;
import com.github.laxika.magicalvibes.cards.r.RimrockKnight;
import com.github.laxika.magicalvibes.cards.w.WearTear;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import com.github.laxika.magicalvibes.cards.f.Forest;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({DiscoverTheImpossible.class, GrizzlyBears.class, Opt.class, PlanarIncision.class, BrazenBorrower.class})
class DiscoverTheImpossibleTest extends BaseCardTest {

    @Test
    @DisplayName("Looks at the top five and puts the unchosen cards on the bottom randomly")
    void exilesChosenCardFaceDownAndBottomsTheRest() {
        Card chosenCard = new GrizzlyBears();
        List<Card> topCards = List.of(chosenCard, new Opt(), new GrizzlyBears(), new Opt(), new GrizzlyBears());
        castDiscoverTheImpossible(topCards);

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        assertThat(gd.playerHands.get(player1.getId())).contains(chosenCard);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrderElementsOf(topCards.subList(1, 5));
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(chosenCard);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Offers an eligible instant to cast for free or put into hand")
    void eligibleInstantCanBeCastForFree() {
        Card chosenCard = new Opt();
        List<Card> topCards = List.of(chosenCard, new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears(), new GrizzlyBears());
        castDiscoverTheImpossible(topCards);

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.LibraryCardChosen(0));

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(chosenCard);
        assertThat(gd.exiledCards).filteredOn(entry -> entry.card().getId().equals(chosenCard.getId()))
                .allMatch(ExiledCardEntry::faceDown);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, true);

        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.Scry.class);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.ScryOrder(List.of(0), List.of()));

        harness.assertInGraveyard(player1, "Opt");
        assertThat(gd.getPlayerExiledCards(player1.getId())).doesNotContain(chosenCard);
    }

    @Test
    @DisplayName("Declining the free cast puts the selected instant into hand")
    void decliningFreeCastPutsCardIntoHand() {
        Card chosenCard = new PlanarIncision();
        castDiscoverTheImpossible(List.of(chosenCard));

        harness.handleCardChosen(player1, 0);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(chosenCard);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).doesNotContain(chosenCard);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("An instant with mana value above two goes into hand without a casting offer")
    void expensiveInstantGoesIntoHand() {
        Card chosenCard = new DiscoverTheImpossible();
        castDiscoverTheImpossible(List.of(chosenCard));

        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(chosenCard);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("An eligible two-mana instant goes into hand if it has no legal targets")
    void uncastableInstantGoesIntoHand() {
        Card chosenCard = new PlanarIncision();
        castDiscoverTheImpossible(List.of(chosenCard));
        harness.handleCardChosen(player1, 0);

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(chosenCard);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Unlooked-at cards stay above the randomly bottomed cards")
    void bottomsOnlyTheUnchosenLookedAtCards() {
        Card chosenCard = new DiscoverTheImpossible();
        Card second = new DiscoverTheImpossible();
        Card third = new DiscoverTheImpossible();
        Card fourth = new DiscoverTheImpossible();
        Card fifth = new DiscoverTheImpossible();
        Card sixth = new DiscoverTheImpossible();
        Card seventh = new DiscoverTheImpossible();
        castDiscoverTheImpossible(List.of(chosenCard, second, third, fourth, fifth, sixth, seventh));

        harness.handleCardChosen(player1, 0);

        List<Card> library = gd.playerDecks.get(player1.getId());
        assertThat(library).hasSize(6);
        assertThat(library.subList(0, 2)).containsExactly(sixth, seventh);
        assertThat(library.subList(2, 6)).containsExactlyInAnyOrder(second, third, fourth, fifth);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(chosenCard);
    }

    @Test
    @DisplayName("An empty library resolves without a choice or a draw")
    void emptyLibraryResolvesWithoutChoice() {
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(new DiscoverTheImpossible()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Discover the Impossible");
    }

    @Test
    @DisplayName("A creature card with an eligible instant Adventure can be offered for a free cast")
    void offersEligibleAdventureDespiteCreatureFrontFace() {
        harness.addToBattlefield(player2, new GrizzlyBears());
        Card chosenCard = new BrazenBorrower();
        castDiscoverTheImpossible(List.of(chosenCard));

        harness.handleCardChosen(player1, 0);

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(chosenCard);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(chosenCard);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
    }

    @Test
    @CardUsed(FireIce.class)
    @DisplayName("A split instant qualifies by the mana value of the half being cast, not the whole card")
    void splitInstantQualifiesByItsHalfManaValue() {
        FireIce fireIce = new FireIce();
        Permanent bears = harness.addToBattlefieldAndReturn(player2, new GrizzlyBears());
        castDiscoverTheImpossible(List.of(fireIce));

        harness.handleCardChosen(player1, 0);
        // Fire // Ice has mana value 4, but each half's is 2 (CR 709.3a).
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class).options())
                .containsExactly("Fire — Fire deals 2 damage divided as you choose among one or two targets",
                        "Ice — Tap target permanent. Draw a card");
        harness.handleListChoice(player1, "Ice — Tap target permanent. Draw a card");
        harness.handlePermanentChosen(player1, bears.getId());

        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Ice");
        harness.passBothPriorities();

        assertThat(bears.isTapped()).isTrue();
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(fireIce);
    }

    @Test
    @CardUsed(WearTear.class)
    @DisplayName("A split instant with no half that can be cast is put into hand")
    void splitInstantWithoutCastableHalfGoesIntoHand() {
        WearTear wearTear = new WearTear();
        castDiscoverTheImpossible(List.of(wearTear));

        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(wearTear);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @CardUsed(DiscoveryDispersal.class)
    @DisplayName("A split card whose only half with mana value two or less is a sorcery goes into hand without a casting offer")
    void splitCardWithOnlyCheapSorceryHalfGoesIntoHand() {
        Card discoveryDispersal = new DiscoveryDispersal();
        castDiscoverTheImpossible(List.of(discoveryDispersal));

        harness.handleCardChosen(player1, 0);

        // Discovery is a sorcery with mana value 2; Dispersal an instant with mana value 5 (CR 709.3a).
        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.stack).isEmpty();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(discoveryDispersal);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @CardUsed(RimrockKnight.class)
    @DisplayName("An adventurer card is cast only as its instant Adventure, not as its creature, though both have mana value 2 or less")
    void adventurerCardIsCastOnlyAsItsInstantAdventure() {
        Permanent bears = harness.addToBattlefieldAndReturn(player1, new GrizzlyBears());
        Card knight = new RimrockKnight();
        castDiscoverTheImpossible(List.of(knight));

        harness.handleCardChosen(player1, 0);
        harness.handleMayAbilityChosen(player1, true);

        // Rimrock Knight is a creature with mana value 2; Boulder Rush an instant with mana value 1.
        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        harness.handlePermanentChosen(player1, bears.getId());
        assertThat(gd.stack).anyMatch(entry -> entry.getPhysicalCard() != null
                && entry.getPhysicalCard().getId().equals(knight.getId())
                && entry.getCard().getName().equals("Boulder Rush"));
    }

    @Test
    @CardUsed(FlamescrollCelebrant.class)
    @DisplayName("A modal double-faced card is cast as its instant back face when its front face is a creature")
    void modalDoubleFacedCardIsCastAsItsInstantBackFace() {
        Card celebrant = new FlamescrollCelebrant();
        castDiscoverTheImpossible(List.of(celebrant));

        harness.handleCardChosen(player1, 0);

        // Flamescroll Celebrant is a creature with mana value 2; Revel in Silence an instant with mana value 2.
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.ColorChoice.class)).isNull();
        assertThat(gd.stack.getLast().getCard().getName()).isEqualTo("Revel in Silence");
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(celebrant);
    }

    @Test
    @DisplayName("The log doesn't name the face-down card that goes to hand without a casting offer (CR 406.3)")
    void logDoesNotNameCardPutIntoHand() {
        Card bears = new GrizzlyBears();
        castDiscoverTheImpossible(List.of(bears));

        harness.handleCardChosen(player1, 0);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(bears);
        assertThat(gameLogContains("no card can be cast this way.")).isTrue();
        assertThat(gameLogContains("puts a face-down card from exile into their hand.")).isTrue();
        assertThat(gameLogContains("Grizzly Bears")).isFalse();
    }

    @Test
    @DisplayName("Declining the free cast doesn't name the face-down card in the log (CR 406.3)")
    void decliningDoesNotNameCard() {
        Card incision = new PlanarIncision();
        castDiscoverTheImpossible(List.of(incision));
        harness.handleCardChosen(player1, 0);

        harness.handleMayAbilityChosen(player1, false);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(incision);
        assertThat(gameLogContains("declines to play a face-down card.")).isTrue();
        assertThat(gameLogContains("puts a face-down card from exile into their hand.")).isTrue();
        assertThat(gameLogContains("Planar Incision")).isFalse();
    }

    @Test
    @DisplayName("A face-down card with no legal target goes to hand without being named in the log (CR 406.3)")
    void cardWithoutTargetIsNotNamed() {
        Card incision = new PlanarIncision();
        castDiscoverTheImpossible(List.of(incision));
        harness.handleCardChosen(player1, 0);

        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(incision);
        assertThat(gameLogContains("A face-down card isn't cast.")).isTrue();
        assertThat(gameLogContains("puts a face-down card from exile into their hand.")).isTrue();
        assertThat(gameLogContains("Planar Incision")).isFalse();
    }

    private void castDiscoverTheImpossible(List<Card> topCards) {
        // The only card looked at is exiled without a choice, so a second one gives the choice of the first.
        List<Card> library = new ArrayList<>(topCards);
        if (library.size() == 1) {
            library.add(new Forest());
        }
        harness.setLibrary(player1, library);
        harness.setHand(player1, List.of(new DiscoverTheImpossible()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveInstant(player1, 0);

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNotNull();
    }
}
