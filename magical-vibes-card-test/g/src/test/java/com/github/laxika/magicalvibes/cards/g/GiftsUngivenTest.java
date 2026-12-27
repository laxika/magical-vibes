package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.cards.t.TheCelestialToymaker;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.i.Island;
import com.github.laxika.magicalvibes.cards.l.LeylineOfTheVoid;
import com.github.laxika.magicalvibes.cards.m.Mountain;
import com.github.laxika.magicalvibes.cards.o.ObNixilisUnshackled;
import com.github.laxika.magicalvibes.cards.o.OmnipresentImpostor;
import com.github.laxika.magicalvibes.cards.p.Plains;
import com.github.laxika.magicalvibes.cards.s.Swamp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.PendingPileSeparation;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.LibraryHistoryFixtures;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({GiftsUngiven.class, Island.class, Forest.class, Mountain.class, Plains.class, Swamp.class,
        LeylineOfTheVoid.class, ObNixilisUnshackled.class, OmnipresentImpostor.class})
class GiftsUngivenTest extends BaseCardTest {

    private void castGiftsUngiven(List<Card> library) {
        harness.setLibrary(player1, library);
        harness.setHand(player1, List.of(new GiftsUngiven()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.castAndResolveInstant(player1, 0, player2.getId());
    }

    private void pickFromLibrary(String name) {
        List<String> offered = offeredNames();
        int index = offered.indexOf(name);
        assertThat(index).isGreaterThanOrEqualTo(0);
        harness.handleCardChosen(player1, index);
    }

    private List<String> offeredNames() {
        return gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)
                .params().cards().stream().map(Card::getName).toList();
    }

    private PendingInteraction.MultiGraveyardChoice opponentChoice() {
        return gd.interaction.activeInteraction(PendingInteraction.MultiGraveyardChoice.class);
    }

    @Test
    @DisplayName("Opponent chooses two of the four revealed cards for the graveyard; the rest go to hand")
    void opponentChoosesTwoForGraveyard() {
        Card island = new Island();
        Card mountain = new Mountain();
        Card forest = new Forest();
        Card plains = new Plains();
        castGiftsUngiven(List.of(island, mountain, forest, plains));

        pickFromLibrary("Island");
        pickFromLibrary("Mountain");
        pickFromLibrary("Forest");
        pickFromLibrary("Plains");

        PendingInteraction.MultiGraveyardChoice choice = opponentChoice();
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(player2.getId());
        assertThat(choice.validCardIds()).hasSize(4);
        assertThat(choice.minCount()).isEqualTo(2);
        assertThat(choice.maxCount()).isEqualTo(2);

        harness.handleMultipleCardsChosen(player2, List.of(mountain.getId(), plains.getId()));

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(mountain, plains);
        assertThat(gd.playerHands.get(player1.getId())).contains(island, forest);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.hasPendingInteraction(PendingPileSeparation.class)).isFalse();
        harness.assertInGraveyard(player1, "Gifts Ungiven");
    }

    @Test
    @DisplayName("Each pick must have a different name")
    void picksMustHaveDifferentNames() {
        castGiftsUngiven(List.of(new Island(), new Island(), new Mountain()));

        pickFromLibrary("Island");

        assertThat(offeredNames()).containsExactly("Mountain");
    }

    @Test
    @DisplayName("Stopping the search early still hands the smaller pool to the opponent")
    void stoppingEarlyStillOffersTheFoundCards() {
        Card island = new Island();
        Card mountain = new Mountain();
        Card forest = new Forest();
        castGiftsUngiven(List.of(island, mountain, forest));

        pickFromLibrary("Island");
        pickFromLibrary("Mountain");
        pickFromLibrary("Forest");

        harness.handleMultipleCardsChosen(player2, List.of(island.getId(), mountain.getId()));

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(island, mountain);
        assertThat(gd.playerHands.get(player1.getId())).contains(forest);
    }

    @Test
    @DisplayName("Declining a later pick hands the cards found so far to the opponent")
    void decliningALaterPickKeepsTheFoundCards() {
        Card island = new Island();
        Card mountain = new Mountain();
        castGiftsUngiven(List.of(island, mountain, new Forest(), new Plains()));

        pickFromLibrary("Island");
        pickFromLibrary("Mountain");
        harness.handleCardChosen(player1, -1);

        PendingInteraction.MultiGraveyardChoice choice = opponentChoice();
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).containsExactlyInAnyOrder(island.getId(), mountain.getId());

        harness.handleMultipleCardsChosen(player2, List.of(island.getId(), mountain.getId()));

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(island, mountain);
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
    }

    @Test
    @DisplayName("Finding a single card lets the opponent send only that one to the graveyard")
    void singleFoundCardIsTheOnlyChoice() {
        Card island = new Island();
        castGiftsUngiven(List.of(island));

        pickFromLibrary("Island");

        PendingInteraction.MultiGraveyardChoice choice = opponentChoice();
        assertThat(choice).isNotNull();
        assertThat(choice.minCount()).isEqualTo(1);
        assertThat(choice.maxCount()).isEqualTo(1);

        harness.handleMultipleCardsChosen(player2, List.of(island.getId()));

        assertThat(gd.playerGraveyards.get(player1.getId())).contains(island);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContain(island);
    }

    @Test
    @DisplayName("Declining the first pick finds nothing and the spell simply finishes")
    void decliningTheSearchFindsNothing() {
        castGiftsUngiven(List.of(new Island(), new Mountain()));

        harness.handleCardChosen(player1, -1);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).hasSize(2);
        harness.assertInGraveyard(player1, "Gifts Ungiven");
    }

    @Test
    @DisplayName("The opponent must choose the full two cards")
    void opponentCannotChooseFewerThanTwo() {
        Card island = new Island();
        castGiftsUngiven(List.of(island, new Mountain(), new Forest(), new Plains()));

        pickFromLibrary("Island");
        pickFromLibrary("Mountain");
        pickFromLibrary("Forest");
        pickFromLibrary("Plains");

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player2, List.of(island.getId())))
                .isInstanceOf(IllegalStateException.class);
        assertThat(opponentChoice()).isNotNull();
    }

    @Test
    @DisplayName("The search stops after four cards even when the library has more eligible cards")
    void searchIsCappedAtFourCards() {
        Card island = new Island();
        Card mountain = new Mountain();
        Card forest = new Forest();
        Card plains = new Plains();
        Card swamp = new Swamp();
        castGiftsUngiven(List.of(island, mountain, forest, plains, swamp));

        pickFromLibrary("Island");
        pickFromLibrary("Mountain");
        pickFromLibrary("Forest");
        pickFromLibrary("Plains");

        PendingInteraction.MultiGraveyardChoice choice = opponentChoice();
        assertThat(choice).isNotNull();
        assertThat(choice.validCardIds()).hasSize(4).doesNotContain(swamp.getId());
        harness.handleMultipleCardsChosen(player2, List.of(island.getId(), mountain.getId()));
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(swamp);
    }

    @Test
    @DisplayName("An empty library makes the spell finish without opening a choice")
    void emptyLibraryFinishesWithoutAChoice() {
        castGiftsUngiven(List.of());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        harness.assertInGraveyard(player1, "Gifts Ungiven");
    }

    @Test
    @DisplayName("Leyline of the Void exiles the chosen cards while the remaining cards go to hand")
    void chosenCardsRespectGraveyardReplacement() {
        harness.addToBattlefield(player2, new LeylineOfTheVoid());
        Card island = new Island();
        Card mountain = new Mountain();
        Card forest = new Forest();
        Card plains = new Plains();
        castGiftsUngiven(List.of(island, mountain, forest, plains));

        pickFromLibrary("Island");
        pickFromLibrary("Mountain");
        pickFromLibrary("Forest");
        pickFromLibrary("Plains");
        harness.handleMultipleCardsChosen(player2, List.of(island.getId(), mountain.getId()));

        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(island, mountain);
        assertThat(gd.playerGraveyards.get(player1.getId())).doesNotContain(island, mountain);
        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(forest, plains);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The caster cannot make the targeted opponent's choice")
    void casterCannotChooseTheGraveyardCards() {
        Card island = new Island();
        Card mountain = new Mountain();
        castGiftsUngiven(List.of(island, mountain));
        pickFromLibrary("Island");
        pickFromLibrary("Mountain");

        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(island.getId(), mountain.getId())))
                .isInstanceOf(IllegalStateException.class);

        assertThat(opponentChoice().playerId()).isEqualTo(player2.getId());
        harness.handleMultipleCardsChosen(player2, List.of(island.getId(), mountain.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(island, mountain);
        assertThat(gd.playerHands.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("Gifts Ungiven cannot target its own caster")
    void cannotTargetSelf() {
        harness.setHand(player1, List.of(new GiftsUngiven()));
        harness.addMana(player1, ManaColor.COLORLESS, 3);
        harness.addMana(player1, ManaColor.BLUE, 1);

        assertThatThrownBy(() -> harness.castInstant(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Searching an empty library is still a search: an opponent's Ob Nixilis triggers once")
    void searchingAnEmptyLibraryIsRecorded() {
        harness.addToBattlefield(player2, new ObNixilisUnshackled());
        harness.setLife(player1, 30);

        castGiftsUngiven(List.of());
        resolveAllTriggers();

        assertThat(LibraryHistoryFixtures.searchers(gd)).containsExactly(player1.getId());
        harness.assertLife(player1, 20);
    }

    @Test
    @DisplayName("Cards with all card names can be found in place of any of the cards with different names")
    void cardsWithAllCardNamesReplaceSearchedCards() {
        castGiftsUngiven(List.of(new Island(), new OmnipresentImpostor(), new OmnipresentImpostor(), new Forest()));

        pickFromLibrary("Island");
        pickFromLibrary("Omnipresent Impostor");
        pickFromLibrary("Omnipresent Impostor");
        pickFromLibrary("Forest");

        assertThat(opponentChoice().validCardIds()).hasSize(4);
    }

    @Test
    @DisplayName("Choosing two of the revealed cards groups nothing into piles: The Celestial Toymaker counts no such spell")
    void choosingCardsIsNoPile() {
        harness.addToBattlefield(player1, new TheCelestialToymaker());
        Card island = new Island();
        Card mountain = new Mountain();
        castGiftsUngiven(List.of(island, mountain, new Forest()));
        pickFromLibrary("Island");
        pickFromLibrary("Mountain");
        pickFromLibrary("Forest");
        harness.handleMultipleCardsChosen(player2, List.of(island.getId(), mountain.getId()));

        harness.passUntil(TurnStep.END_STEP);
        resolveAllTriggers();

        harness.assertLife(player2, 20);
    }
}
