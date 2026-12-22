package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.r.RampantGrowth;
import com.github.laxika.magicalvibes.cards.s.SadisticSacrament;
import com.github.laxika.magicalvibes.cards.s.SphereOfResistance;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({ArchiveTrap.class, Forest.class, GrizzlyBears.class, RampantGrowth.class, SadisticSacrament.class,
        SphereOfResistance.class})
class ArchiveTrapTest extends BaseCardTest {

    @Test
    @DisplayName("Mills thirteen cards from a target opponent's library")
    void millsThirteenCards() {
        harness.setLibrary(player2, libraryOfThirteen());
        harness.setHand(player1, List.of(new ArchiveTrap()));
        addArchiveTrapMana();

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).hasSize(13);
    }

    @Test
    @DisplayName("Cannot use the free alternate cost before an opponent searches")
    void alternateCostRequiresOpponentSearch() {
        harness.setHand(player1, List.of(new ArchiveTrap()));

        assertThatThrownBy(() -> harness.castInstantWithAlternateCost(
                player1, 0, player2.getId(), List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Uses the free alternate cost after an opponent searches their library")
    void usesFreeAlternateCostAfterOpponentSearches() {
        harness.setLibrary(player2, List.of(new Forest()));
        harness.setHand(player2, List.of(new RampantGrowth()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        harness.castAndResolveSorcery(player2, 0, 0);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.LibrarySearch.class);
        harness.handleCardChosen(player2, 0);

        harness.setLibrary(player2, libraryOfThirteen());
        harness.setHand(player1, List.of(new ArchiveTrap()));
        harness.castInstantWithAlternateCost(player1, 0, player2.getId(), List.of());
        harness.passBothPriorities();

        assertThat(gd.playerGraveyards.get(player2.getId()))
                .filteredOn(card -> card instanceof GrizzlyBears)
                .hasSize(13);
    }

    @Test
    @DisplayName("Only targets an opponent")
    void cannotTargetController() {
        harness.setHand(player1, List.of(new ArchiveTrap()));
        addArchiveTrapMana();

        assertThatThrownBy(() -> harness.castInstant(player1, 0, player1.getId()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Mills the whole library when it has fewer than thirteen cards")
    void millsOnlyRemainingCardsInShortLibrary() {
        Card first = new Forest();
        Card second = new Forest();
        harness.setLibrary(player2, List.of(first, second));
        harness.setHand(player1, List.of(new ArchiveTrap()));
        addArchiveTrapMana();

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactlyInAnyOrder(first, second);
    }

    @Test
    @DisplayName("Mills exactly the top thirteen cards and leaves the rest in order")
    void millsExactlyThirteenAndLeavesTheRest() {
        List<Card> library = IntStream.range(0, 16)
                .mapToObj(ignored -> (Card) new Forest()).toList();
        harness.setLibrary(player2, library);
        harness.setHand(player1, List.of(new ArchiveTrap()));
        addArchiveTrapMana();

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gd.playerDecks.get(player2.getId())).containsExactlyElementsOf(library.subList(13, 16));
        assertThat(gd.playerGraveyards.get(player2.getId()))
                .containsExactlyInAnyOrderElementsOf(library.subList(0, 13));
    }

    @Test
    @DisplayName("Is free after an opponent searches their library without finding a card")
    void freeCostRemainsAvailableAfterFailingToFind() {
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));
        harness.setHand(player2, List.of(new RampantGrowth()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveSorcery(player2, 0, 0);
        harness.handleCardChosen(player2, -1);
        harness.setHand(player1, List.of(new ArchiveTrap()));

        harness.castInstantWithAlternateCost(player1, 0, player2.getId(), List.of());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).filteredOn(card -> card instanceof Forest).hasSize(2);
    }

    @Test
    @DisplayName("Is not free when only its controller searched their own library")
    void controllerSearchDoesNotEnableFreeCost() {
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setHand(player1, List.of(new RampantGrowth(), new ArchiveTrap()));
        harness.addMana(player1, ManaColor.GREEN, 2);
        harness.castAndResolveSorcery(player1, 0, 0);
        harness.handleCardChosen(player1, 0);

        assertThatThrownBy(() -> harness.castInstantWithAlternateCost(player1, 0, player2.getId(), List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Is free after an opponent searches their own empty library")
    void opponentSearchingOwnEmptyLibraryEnablesFreeCost() {
        harness.setLibrary(player2, List.of());
        harness.setHand(player2, List.of(new SadisticSacrament()));
        harness.addMana(player2, ManaColor.BLACK, 3);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveSorcery(player2, 0, player2.getId());
        harness.setLibrary(player2, List.of(new Forest()));
        harness.setHand(player1, List.of(new ArchiveTrap()));

        harness.castInstantWithAlternateCost(player1, 0, player2.getId(), List.of());
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player2.getId())).filteredOn(card -> card instanceof Forest).hasSize(1);
    }

    @Test
    @DisplayName("Is not free when an opponent searched another player's library")
    void opponentSearchingAnotherPlayersLibraryDoesNotEnableFreeCost() {
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setHand(player2, List.of(new SadisticSacrament()));
        harness.addMana(player2, ManaColor.BLACK, 3);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveSorcery(player2, 0, player1.getId());
        harness.handleCardChosen(player2, -1);
        harness.setHand(player1, List.of(new ArchiveTrap()));

        assertThatThrownBy(() -> harness.castInstantWithAlternateCost(player1, 0, player2.getId(), List.of()))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    @DisplayName("Is no longer free on the turn after an opponent searched their library")
    void searchDuringPreviousTurnDoesNotEnableFreeCost() {
        opponentSearchesTheirLibrary();
        harness.setHand(player1, List.of(new ArchiveTrap()));

        harness.passUntil(player1, TurnStep.UPKEEP);

        assertThatThrownBy(() -> harness.castInstantWithAlternateCost(player1, 0, player2.getId(), List.of()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Archive Trap");
    }

    @Test
    @DisplayName("Can still be cast for its mana cost after an opponent searched their library")
    void manaCostCanBePaidAfterOpponentSearches() {
        opponentSearchesTheirLibrary();
        harness.setLibrary(player2, libraryOfThirteen());
        harness.setHand(player1, List.of(new ArchiveTrap()));
        addArchiveTrapMana();

        harness.castAndResolveInstant(player1, 0, player2.getId());

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    @Test
    @DisplayName("A cost increase has to be paid on top of the free alternate cost")
    void costIncreaseAppliesToFreeAlternateCost() {
        opponentSearchesTheirLibrary();
        harness.addToBattlefield(player2, new SphereOfResistance());
        harness.setLibrary(player2, libraryOfThirteen());
        harness.setHand(player1, List.of(new ArchiveTrap()));

        assertThatThrownBy(() -> harness.castInstantWithAlternateCost(player1, 0, player2.getId(), List.of()))
                .isInstanceOf(IllegalStateException.class);
        harness.assertInHand(player1, "Archive Trap");

        harness.addMana(player1, ManaColor.COLORLESS, 1);
        harness.castInstantWithAlternateCost(player1, 0, player2.getId(), List.of());
        harness.passBothPriorities();

        assertThat(gd.playerManaPools.get(player1.getId()).getTotalAllMana()).isZero();
        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
    }

    private void opponentSearchesTheirLibrary() {
        harness.setLibrary(player2, List.of(new Forest(), new Forest()));
        harness.setHand(player2, List.of(new RampantGrowth()));
        harness.addMana(player2, ManaColor.GREEN, 2);
        harness.forceActivePlayer(player2);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();
        harness.castAndResolveSorcery(player2, 0, 0);
        harness.handleCardChosen(player2, 0);
    }

    private void addArchiveTrapMana() {
        harness.addMana(player1, ManaColor.BLUE, 2);
        harness.addMana(player1, ManaColor.COLORLESS, 3);
    }

    private List<Card> libraryOfThirteen() {
        return IntStream.range(0, 13)
                .mapToObj(ignored -> (Card) new GrizzlyBears())
                .toList();
    }
}
