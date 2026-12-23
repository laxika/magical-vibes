package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.a.ActOfTreason;
import com.github.laxika.magicalvibes.cards.m.Murder;
import com.github.laxika.magicalvibes.cards.s.SlaveringBranchsnapper;
import com.github.laxika.magicalvibes.cards.s.SplitUp;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({BashfulBeastie.class, ActOfTreason.class, Murder.class, SlaveringBranchsnapper.class, SplitUp.class})
class BashfulBeastieTest extends BaseCardTest {

    @Test
    @DisplayName("When it dies, one of the top two cards is manifested and the other goes to the graveyard")
    void diesAndManifestsDread() {
        Permanent beastie = harness.addToBattlefieldAndReturn(player1, new BashfulBeastie());
        Card manifestedCard = new SlaveringBranchsnapper();
        Card graveyardCard = new SlaveringBranchsnapper();
        harness.setLibrary(player1, List.of(manifestedCard, graveyardCard));
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveInstant(player1, 0, beastie.getId());
        harness.passBothPriorities();

        PendingInteraction.LibraryRevealChoice choice = gd.interaction
                .activeInteraction(PendingInteraction.LibraryRevealChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.allCards()).containsExactly(manifestedCard, graveyardCard);

        harness.handleMultipleCardsChosen(player1, List.of(manifestedCard.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId()))
                .anyMatch(permanent -> permanent.isManifested()
                        && permanent.getCard().getId().equals(manifestedCard.getId()));
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(graveyardCard);
    }

    @Test
    @DisplayName("A library's only card is manifested and can be turned face up for its mana cost")
    void manifestsTheOnlyLibraryCardAndCanTurnItFaceUpForItsManaCost() {
        Permanent beastie = harness.addToBattlefieldAndReturn(player1, new BashfulBeastie());
        Card manifestedCard = new SlaveringBranchsnapper();
        harness.setLibrary(player1, List.of(manifestedCard));
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveInstant(player1, 0, beastie.getId());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(manifestedCard.getId()));

        Permanent manifested = gd.playerBattlefields.get(player1.getId()).getFirst();
        assertThat(manifested.isManifested()).isTrue();
        assertThat(manifested.isFaceDown()).isTrue();
        assertThat(gd.playerGraveyards.get(player1.getId()))
                .hasSize(2).contains(beastie.getCard()).doesNotContain(manifestedCard);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();

        harness.addMana(player1, ManaColor.GREEN, 6);
        harness.turnFaceUp(player1, 0);

        assertThat(manifested.isFaceDown()).isFalse();
        assertThat(manifested.getCard().getId()).isEqualTo(manifestedCard.getId());
    }

    @Test
    @DisplayName("The second card can be manifested even if it isn't a creature card")
    void canChooseTheSecondCardAndManifestANoncreature() {
        Permanent beastie = harness.addToBattlefieldAndReturn(player1, new BashfulBeastie());
        Card graveyardCard = new SlaveringBranchsnapper();
        Card manifestedCard = new Murder();
        harness.setLibrary(player1, List.of(graveyardCard, manifestedCard));
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveInstant(player1, 0, beastie.getId());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(manifestedCard.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement().satisfies(permanent -> {
            assertThat(permanent.isManifested()).isTrue();
            assertThat(permanent.isFaceDown()).isTrue();
            assertThat(permanent.getCard().getId()).isEqualTo(manifestedCard.getId());
        });
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(graveyardCard).doesNotContain(manifestedCard);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("An opponent's Beastie manifests from that opponent's library")
    void opponentControlledBeastieManifestsFromItsControllersLibrary() {
        Permanent beastie = harness.addToBattlefieldAndReturn(player2, new BashfulBeastie());
        Card manifestedCard = new SlaveringBranchsnapper();
        Card graveyardCard = new Murder();
        Card untouchedCard = new BashfulBeastie();
        harness.setLibrary(player2, List.of(manifestedCard, graveyardCard));
        harness.setLibrary(player1, List.of(untouchedCard));
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveInstant(player1, 0, beastie.getId());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player2, List.of(manifestedCard.getId()));

        assertThat(gd.playerBattlefields.get(player2.getId())).singleElement().satisfies(permanent -> {
            assertThat(permanent.isManifested()).isTrue();
            assertThat(permanent.getCard().getId()).isEqualTo(manifestedCard.getId());
        });
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(beastie.getCard(), graveyardCard);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(untouchedCard);
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("A stolen Beastie manifests from the library of the player who controlled it as it died")
    void stolenBeastieManifestsForItsLastController() {
        Permanent beastie = harness.addToBattlefieldAndReturn(player2, new BashfulBeastie());
        Card manifestedCard = new SlaveringBranchsnapper();
        Card graveyardCard = new Murder();
        Card ownersCard = new SlaveringBranchsnapper();
        harness.setLibrary(player1, List.of(manifestedCard, graveyardCard));
        harness.setLibrary(player2, List.of(ownersCard));
        harness.setHand(player1, List.of(new ActOfTreason(), new Murder()));
        harness.addMana(player1, ManaColor.RED, 3);
        harness.castAndResolveSorcery(player1, 0, beastie.getId());
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveInstant(player1, 0, beastie.getId());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(manifestedCard.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement().satisfies(permanent -> {
            assertThat(permanent.isManifested()).isTrue();
            assertThat(permanent.getCard().getId()).isEqualTo(manifestedCard.getId());
        });
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(graveyardCard);
        assertThat(gd.playerGraveyards.get(player2.getId())).containsExactly(beastie.getCard());
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(ownersCard);
    }

    @Test
    @DisplayName("A manifested Beastie that dies face down doesn't manifest dread")
    void faceDownBeastieDoesNotTrigger() {
        Card nextCard = new SlaveringBranchsnapper();
        Card lastCard = new SlaveringBranchsnapper();
        Permanent manifested = manifestAnotherBeastie(nextCard, lastCard);
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveInstant(player1, 0, manifested.getId());

        assertThat(gd.stack).isEmpty();
        assertThat(gd.interaction.isAwaitingInput()).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(nextCard, lastCard);
    }

    @Test
    @DisplayName("A manifested Beastie that was turned face up manifests dread when it dies")
    void turnedFaceUpBeastieTriggers() {
        Card nextCard = new SlaveringBranchsnapper();
        Card lastCard = new SlaveringBranchsnapper();
        Permanent manifested = manifestAnotherBeastie(nextCard, lastCard);
        harness.addMana(player1, ManaColor.GREEN, 5);
        harness.turnFaceUp(player1, 0);
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveInstant(player1, 0, manifested.getId());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(lastCard.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement().satisfies(permanent -> {
            assertThat(permanent.isManifested()).isTrue();
            assertThat(permanent.getCard().getId()).isEqualTo(lastCard.getId());
        });
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(nextCard);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @DisplayName("When both players' Beasties die together, each player manifests dread, the nonactive player first")
    void simultaneousDeathsManifestForEachController() {
        harness.addToBattlefield(player1, new BashfulBeastie());
        harness.addToBattlefield(player2, new BashfulBeastie());
        Card activePlayersCard = new SlaveringBranchsnapper();
        Card nonactivePlayersCard = new SlaveringBranchsnapper();
        harness.setLibrary(player1, List.of(activePlayersCard, new Murder()));
        harness.setLibrary(player2, List.of(nonactivePlayersCard, new Murder()));
        harness.setHand(player1, List.of(new SplitUp()));
        harness.addMana(player1, ManaColor.WHITE, 3);

        harness.castAndResolveSorcery(player1, 0, 1);
        assertThat(gd.stack).hasSize(2);
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player2, List.of(nonactivePlayersCard.getId()));
        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(activePlayersCard.getId()));

        assertThat(gd.playerBattlefields.get(player1.getId())).singleElement()
                .satisfies(permanent -> assertThat(permanent.getCard().getId()).isEqualTo(activePlayersCard.getId()));
        assertThat(gd.playerBattlefields.get(player2.getId())).singleElement()
                .satisfies(permanent -> assertThat(permanent.getCard().getId()).isEqualTo(nonactivePlayersCard.getId()));
        assertThat(gd.stack).isEmpty();
    }

    /** Kills a Beastie of player1's to manifest a second one, leaving the given cards in the library. */
    private Permanent manifestAnotherBeastie(Card... remainingLibrary) {
        Permanent beastie = harness.addToBattlefieldAndReturn(player1, new BashfulBeastie());
        Card manifestedBeastie = new BashfulBeastie();
        List<Card> library = new ArrayList<>(List.of(manifestedBeastie, new Murder()));
        library.addAll(List.of(remainingLibrary));
        harness.setLibrary(player1, library);
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);
        harness.castAndResolveInstant(player1, 0, beastie.getId());
        harness.passBothPriorities();
        harness.handleMultipleCardsChosen(player1, List.of(manifestedBeastie.getId()));
        return gd.playerBattlefields.get(player1.getId()).getFirst();
    }

    @Test
    @DisplayName("With an empty library, nothing is manifested and no choice is asked for")
    void emptyLibraryDoesNotCreateACreatureOrRequireAChoice() {
        Permanent beastie = harness.addToBattlefieldAndReturn(player1, new BashfulBeastie());
        harness.setLibrary(player1, List.of());
        harness.setHand(player1, List.of(new Murder()));
        harness.addMana(player1, ManaColor.BLACK, 3);

        harness.castAndResolveInstant(player1, 0, beastie.getId());
        harness.passBothPriorities();

        assertThat(gd.playerBattlefields.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibraryRevealChoice.class)).isNull();
        assertThat(gd.stack).isEmpty();
        harness.assertInGraveyard(player1, "Bashful Beastie");
    }
}
