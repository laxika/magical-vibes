package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.a.AvenMindcensor;
import com.github.laxika.magicalvibes.cards.g.GarrisonExcavator;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.m.MindlockOrb;
import com.github.laxika.magicalvibes.cards.o.ObNixilisUnshackled;
import com.github.laxika.magicalvibes.cards.o.OppositionAgent;
import com.github.laxika.magicalvibes.cards.s.Shock;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.InteractionOptions;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.rules.LibraryEvent;
import com.github.laxika.magicalvibes.service.interaction.InteractionAnswer;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import com.github.laxika.magicalvibes.testutil.LibraryHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({Doomsday.class, GrizzlyBears.class, LlanowarElves.class, Shock.class})
class DoomsdayTest extends BaseCardTest {

    private void cast() {
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.setHand(player1, List.of(new Doomsday()));
        harness.castAndResolveSorcery(player1, 0, 0);
    }

    @Test
    @DisplayName("Choice and reordering finish before the controller loses half life")
    void choiceAndReorderingFinishBeforeLifeLoss() {
        Card shock = new Shock();
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        harness.setLibrary(player1, List.of(shock, bears));
        harness.setGraveyard(player1, List.of(elves));
        harness.setLife(player1, 20);

        cast();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.CardPick.class);
        harness.assertLife(player1, 20);

        harness.handleMultipleCardsChosen(player1, List.of(shock.getId(), bears.getId(), elves.getId()));
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(0, 1, 2)));

        harness.assertLife(player1, 10);
    }

    @Test
    @DisplayName("Keeping five cards puts them on top and exiles the rest")
    void keepsFiveCardsAndExilesTheRest() {
        Card first = new Shock();
        Card second = new GrizzlyBears();
        Card third = new LlanowarElves();
        Card fourth = new Shock();
        Card fifth = new GrizzlyBears();
        Card sixth = new LlanowarElves();
        harness.setLibrary(player1, List.of(first, second, third));
        harness.setGraveyard(player1, List.of(fourth, fifth, sixth));

        cast();

        harness.handleMultipleCardsChosen(player1,
                List.of(first.getId(), second.getId(), third.getId(), fourth.getId(), fifth.getId()));
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(4, 3, 2, 1, 0)));

        List<Card> library = gd.playerDecks.get(player1.getId());
        assertThat(library).containsExactly(fifth, fourth, third, second, first);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(sixth);
    }

    @Test
    @DisplayName("Keeping all available cards when fewer than five are available allows reordering")
    void keepsAllAvailableCardsWhenFewerThanFiveAndReorders() {
        Card shock = new Shock();
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        harness.setLibrary(player1, List.of(shock, bears));
        harness.setGraveyard(player1, List.of(elves));

        cast();

        harness.handleMultipleCardsChosen(player1, List.of(shock.getId(), bears.getId(), elves.getId()));

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibraryReorder.class);

        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(2, 0, 1)));

        List<Card> library = gd.playerDecks.get(player1.getId());
        assertThat(library).containsExactly(elves, shock, bears);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Keeping all available cards when fewer than five are available exiles nothing")
    void keepsAllCardsWhenFewerThanFiveAreAvailable() {
        Card shock = new Shock();
        Card bears = new GrizzlyBears();
        harness.setLibrary(player1, List.of(shock));
        harness.setGraveyard(player1, List.of(bears));

        cast();

        harness.handleMultipleCardsChosen(player1, List.of(shock.getId(), bears.getId()));
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(0, 1)));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(shock, bears);
        assertThat(gd.getPlayerExiledCards(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Rejects selecting fewer than five cards when at least five are available")
    void requiresFiveCardsWhenEnoughAreAvailable() {
        Card first = new Shock();
        Card second = new GrizzlyBears();
        Card third = new LlanowarElves();
        Card fourth = new Shock();
        Card fifth = new GrizzlyBears();
        Card sixth = new LlanowarElves();
        harness.setLibrary(player1, List.of(first, second, third, fourth, fifth, sixth));

        cast();

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(first.getId(), second.getId(), third.getId(), fourth.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Rejects selecting fewer than all available cards when fewer than five are available")
    void requiresAllCardsWhenFewerThanFiveAreAvailable() {
        Card first = new Shock();
        Card second = new GrizzlyBears();
        harness.setLibrary(player1, List.of(first, second));

        cast();

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1, List.of(first.getId())))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("With five or more available cards, exactly five must be chosen")
    void requiresExactlyFiveCardsWhenPoolIsLarge() {
        List<Card> pool = List.of(
                new Shock(), new GrizzlyBears(), new LlanowarElves(), new Shock(), new GrizzlyBears());
        harness.setLibrary(player1, pool.subList(0, 3));
        harness.setGraveyard(player1, pool.subList(3, 5));

        cast();

        PendingInteraction.CardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(choice).isNotNull();
        assertThat(choice.legalOptions())
                .isEqualTo(new InteractionOptions.MultiCardPick(choice.validCardIds(), 5, 5));
    }

    @Test
    @DisplayName("Half your life loss is rounded up and happens after the card choice")
    void halfLifeRoundedUp() {
        Card shock = new Shock();
        harness.setLibrary(player1, List.of(shock));
        harness.setGraveyard(player1, List.of());
        harness.setLife(player1, 7);

        cast();

        harness.assertLife(player1, 7);
        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));
        harness.assertLife(player1, 3);
    }

    @Test
    @DisplayName("Only the controller's library and graveyard are affected")
    void onlyAffectsController() {
        Card ownLibrary = new Shock();
        harness.setLibrary(player1, List.of(ownLibrary));
        harness.setGraveyard(player1, List.of());

        Card oppLibrary = new GrizzlyBears();
        Card oppGraveyard = new LlanowarElves();
        harness.setLibrary(player2, List.of(oppLibrary));
        harness.setGraveyard(player2, List.of(oppGraveyard));

        cast();
        harness.handleMultipleCardsChosen(player1, List.of(ownLibrary.getId()));

        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(oppLibrary);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(oppGraveyard);
    }

    @Test
    @DisplayName("An empty library and graveyard still cause the life loss without a choice")
    void emptyZonesStillLoseHalfLifeWithoutChoice() {
        harness.setLibrary(player1, List.of());
        harness.setGraveyard(player1, List.of());
        harness.setLife(player1, 20);

        cast();

        harness.assertLife(player1, 10);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Resolving combines library and graveyard into a mandatory choice")
    void promptsChoiceOverLibraryAndGraveyard() {
        Card shock = new Shock();
        Card bears = new GrizzlyBears();
        Card elves = new LlanowarElves();
        harness.setLibrary(player1, List.of(shock, bears));
        harness.setGraveyard(player1, List.of(elves));

        cast();

        PendingInteraction.CardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(shock.getId(), bears.getId(), elves.getId());
        assertThat(choice.legalOptions())
                .isEqualTo(new InteractionOptions.MultiCardPick(choice.validCardIds(), 3, 3));
    }

    @Test
    @DisplayName("Keeping the only available card puts it on top without exiling it")
    void keepSingleCard() {
        Card shock = new Shock();
        harness.setLibrary(player1, List.of(shock));
        harness.setGraveyard(player1, List.of());

        cast();

        harness.handleMultipleCardsChosen(player1, List.of(shock.getId()));

        List<Card> library = gd.playerDecks.get(player1.getId());
        assertThat(library).containsExactly(shock);
        assertThat(gd.getPlayerExiledCards(player1.getId()))
                .doesNotContain(shock);
    }

    @Test
    @CardUsed(MindlockOrb.class)
    @DisplayName("A prohibited library search still searches the graveyard and exiles the library")
    void prohibitedLibrarySearchOnlyKeepsGraveyardCards() {
        Card libraryCard = new Shock();
        Card graveyardCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(libraryCard));
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.addToBattlefield(player2, new MindlockOrb());
        harness.setLife(player1, 7);

        cast();

        PendingInteraction.CardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactly(graveyardCard.getId());
        harness.handleMultipleCardsChosen(player1, List.of(graveyardCard.getId()));

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(graveyardCard);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactly(libraryCard);
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .hasSize(1).allMatch(Doomsday.class::isInstance);
        harness.assertLife(player1, 3);
    }

    @Test
    @CardUsed(ObNixilisUnshackled.class)
    @DisplayName("Searching the library is recorded once whatever is kept: an opponent's Ob Nixilis triggers once")
    void librarySearchIsRecordedOnce() {
        Card libraryCard = new Shock();
        Card graveyardCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(libraryCard));
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.addToBattlefield(player2, new ObNixilisUnshackled());
        harness.setLife(player1, 40);

        cast();
        harness.handleMultipleCardsChosen(player1, List.of(libraryCard.getId(), graveyardCard.getId()));
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(0, 1)));
        resolveAllTriggers();

        assertThat(LibraryHistoryFixtures.searchers(gd)).containsExactly(player1.getId());
        // Half of 40 for Doomsday, then 10 for the one Ob Nixilis trigger.
        harness.assertLife(player1, 10);
    }

    @Test
    @CardUsed({MindlockOrb.class, ObNixilisUnshackled.class})
    @DisplayName("A prohibited library search is not recorded")
    void prohibitedLibrarySearchIsNotRecorded() {
        Card graveyardCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(new Shock()));
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.addToBattlefield(player2, new MindlockOrb());
        harness.addToBattlefield(player2, new ObNixilisUnshackled());
        harness.setLife(player1, 20);

        cast();
        harness.handleMultipleCardsChosen(player1, List.of(graveyardCard.getId()));
        resolveAllTriggers();

        assertThat(gd.turnHistory().events(LibraryEvent.Searched.class)).isEmpty();
        harness.assertLife(player1, 10);
    }

    @Test
    @CardUsed(AvenMindcensor.class)
    @DisplayName("Under an opponent's Aven Mindcensor only the top four library cards can be kept; the rest is exiled")
    void avenMindcensorLimitsTheChoiceToTheTopFour() {
        Card first = new Shock();
        Card second = new GrizzlyBears();
        Card third = new LlanowarElves();
        Card fourth = new Shock();
        Card fifth = new GrizzlyBears();
        Card sixth = new LlanowarElves();
        Card graveyardCard = new Shock();
        harness.setLibrary(player1, List.of(first, second, third, fourth, fifth, sixth));
        harness.setGraveyard(player1, List.of(graveyardCard));
        harness.addToBattlefield(player2, new AvenMindcensor());

        cast();

        PendingInteraction.CardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(first.getId(), second.getId(), third.getId(),
                fourth.getId(), graveyardCard.getId());
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(first.getId(), second.getId(), third.getId(), fourth.getId(), fifth.getId())))
                .isInstanceOf(IllegalStateException.class);

        harness.handleMultipleCardsChosen(player1,
                List.of(first.getId(), second.getId(), third.getId(), fourth.getId(), graveyardCard.getId()));
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(0, 1, 2, 3, 4)));

        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactly(first, second, third, fourth, graveyardCard);
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsExactlyInAnyOrder(fifth, sixth);
    }

    @Test
    @CardUsed(AvenMindcensor.class)
    @DisplayName("Under an opponent's Aven Mindcensor fewer than five findable cards must all be kept")
    void avenMindcensorWithFewerThanFiveFindableCardsKeepsThemAll() {
        List<Card> library = List.of(new Shock(), new GrizzlyBears(), new LlanowarElves(), new Shock(),
                new GrizzlyBears(), new LlanowarElves());
        harness.setLibrary(player1, library);
        harness.setGraveyard(player1, List.of());
        harness.addToBattlefield(player2, new AvenMindcensor());

        cast();

        PendingInteraction.CardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(choice.legalOptions()).isEqualTo(new InteractionOptions.MultiCardPick(
                library.subList(0, 4).stream().map(Card::getId).toList(), 4, 4));
    }

    @Test
    @CardUsed(GarrisonExcavator.class)
    @DisplayName("The graveyard cards leave the graveyard, kept or exiled, for what watches cards leave it")
    void graveyardCardsLeaveTheGraveyard() {
        Card kept = new GrizzlyBears();
        Card inLibrary = new Shock();
        harness.setLibrary(player1, List.of(inLibrary));
        harness.setGraveyard(player1, List.of(kept));
        harness.addToBattlefield(player1, new GarrisonExcavator());

        cast();
        harness.handleMultipleCardsChosen(player1, List.of(inLibrary.getId(), kept.getId()));
        gs.handleInteractionAnswer(gd, player1, new InteractionAnswer.CardOrder(List.of(0, 1)));
        resolveAllTriggers();

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .filteredOn(permanent -> permanent.getCard().isToken()).hasSize(1);
    }

    @Test
    @CardUsed(OppositionAgent.class)
    @DisplayName("Under Opposition Agent its controller chooses the cards of both zones, which are exiled for them")
    void oppositionAgentExilesTheFoundCards() {
        List<Card> library = List.of(new Shock(), new GrizzlyBears(), new LlanowarElves(), new Shock(),
                new GrizzlyBears());
        Card inGraveyard = new LlanowarElves();
        harness.setLibrary(player1, library);
        harness.setGraveyard(player1, List.of(inGraveyard));
        harness.setLife(player1, 20);
        harness.addToBattlefield(player2, new OppositionAgent());

        cast();
        assertThat(gd.interaction.activeInteraction().decidingPlayerId()).isEqualTo(player2.getId());
        List<Card> found = List.of(library.get(0), library.get(1), library.get(2), library.get(3), inGraveyard);
        harness.handleMultipleCardsChosen(player2, found.stream().map(Card::getId).toList());

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).hasSize(6).containsAll(found);
        assertThat(found).allSatisfy(card ->
                assertThat(ExilePlayPermissions.holder(gd, card.getId())).isEqualTo(player2.getId()));
        // "Exile the rest" is Doomsday's own instruction: nobody may play that card.
        assertThat(ExilePlayPermissions.holder(gd, library.get(4).getId())).isNull();
        harness.assertLife(player1, 10);
        assertThat(gd.interaction.activeInteraction()).isNull();
    }
}
