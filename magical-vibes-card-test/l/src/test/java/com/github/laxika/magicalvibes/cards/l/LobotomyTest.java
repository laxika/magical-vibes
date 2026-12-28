package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.m.MindlockOrb;
import com.github.laxika.magicalvibes.cards.p.PsychicSurgery;
import com.github.laxika.magicalvibes.cards.s.StalkingStones;
import com.github.laxika.magicalvibes.cards.t.TrainedArmodon;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({Lobotomy.class, Forest.class, PsychicSurgery.class, StalkingStones.class, TrainedArmodon.class, MindlockOrb.class})
class LobotomyTest extends BaseCardTest {

    @Test
    @DisplayName("Only cards other than basic lands in the revealed hand are choosable")
    void basicLandsAreNotChoosable() {
        castLobotomyAt(List.of(new TrainedArmodon(), new Lobotomy(), new Forest(), new StalkingStones()));

        PendingInteraction.RevealedHandChoice choice = gd.interaction.activeInteraction(PendingInteraction.RevealedHandChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.choosingPlayerId()).isEqualTo(player1.getId());
        assertThat(choosableNames(choice))
                .containsExactlyInAnyOrder("Trained Armodon", "Lobotomy", "Stalking Stones");
    }

    @Test
    @DisplayName("Exiles every copy of the chosen card from the target's hand, graveyard, and library")
    void exilesAllCopiesFromAllZones() {
        TrainedArmodon otherHandCopy = new TrainedArmodon();
        TrainedArmodon libraryCopy = new TrainedArmodon();
        harness.setGraveyard(player2, List.of(new TrainedArmodon()));
        castLobotomyAt(List.of(new TrainedArmodon(), otherHandCopy, new Lobotomy()));
        harness.setLibrary(player2, List.of(libraryCopy));

        chooseFromRevealedHand("Trained Armodon");
        harness.handleMultipleCardsChosen(player1, List.of(otherHandCopy.getId(), libraryCopy.getId()));

        long exiled = gd.getPlayerExiledCards(player2.getId()).stream()
                .filter(card -> card.getName().equals("Trained Armodon")).count();
        assertThat(exiled).isEqualTo(4);
        harness.assertNotInHand(player2, "Trained Armodon");
        harness.assertNotInGraveyard(player2, "Trained Armodon");
        assertThat(gd.playerDecks.get(player2.getId())).noneMatch(card -> card.getName().equals("Trained Armodon"));

        harness.assertInHand(player2, "Lobotomy");
    }

    @Test
    @DisplayName("A nonbasic land can be chosen and exiled")
    void nonbasicLandCanBeChosen() {
        castLobotomyAt(List.of(new StalkingStones(), new TrainedArmodon()));

        chooseFromRevealedHand("Stalking Stones");

        harness.assertNotInHand(player2, "Stalking Stones");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getName().equals("Stalking Stones"));
    }

    @Test
    @DisplayName("Copies on the battlefield are not affected")
    void doesNotAffectBattlefieldCopies() {
        addCreatureReady(player2, new TrainedArmodon());
        castLobotomyAt(List.of(new TrainedArmodon()));

        chooseFromRevealedHand("Trained Armodon");

        harness.assertOnBattlefield(player2, "Trained Armodon");
    }

    @Test
    @DisplayName("With only basic lands in the revealed hand, nothing is exiled but the library may still be searched")
    void searchesLibraryWithNothingToFindWhenHandIsAllBasicLands() {
        castLobotomyAt(List.of(new Forest()));

        PendingInteraction.CardPick search = gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(search).isNotNull();
        assertThat(search.validCardIds()).isEmpty();
        assertThat(harness.promptCardIds(player1)).containsAll(
                gd.playerDecks.get(player2.getId()).stream().map(Card::getId).toList());
        harness.handleMultipleCardsChosen(player1, List.of());

        harness.assertInHand(player2, "Forest");
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Still shuffles the target's library when no card can be chosen")
    void shufflesLibraryWhenNoCardCanBeChosen() {
        harness.setLibrary(player2, List.of(new TrainedArmodon(), new StalkingStones()));
        castLobotomyAt(List.of(new Forest()));
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gameLogContains(" shuffles their library.")).isTrue();
    }

    @Test
    @DisplayName("Shuffling after a choice triggers an opponent's library-shuffle ability")
    void successfulExileTriggersOpponentShuffleAbility() {
        harness.addToBattlefield(player1, new PsychicSurgery());
        harness.setLibrary(player2, List.of(new Forest(), new StalkingStones()));
        castLobotomyAt(List.of(new TrainedArmodon()));

        chooseFromRevealedHand("Trained Armodon");
        harness.handleMultipleCardsChosen(player1, List.of());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.MayAbilityChoice.class))
                .isNotNull();
    }

    @Test
    @DisplayName("With an empty hand, nothing is exiled but the library may still be searched")
    void searchesLibraryWithNothingToFindWhenHandEmpty() {
        castLobotomyAt(List.of());

        PendingInteraction.CardPick search = gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(search).isNotNull();
        assertThat(search.validCardIds()).isEmpty();
        assertThat(harness.promptCardIds(player1)).containsAll(
                gd.playerDecks.get(player2.getId()).stream().map(Card::getId).toList());
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("The caster may target themselves")
    void mayTargetSelf() {
        harness.setHand(player1, List.of(new Lobotomy(), new TrainedArmodon()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveSorcery(player1, 0, player1.getId());

        PendingInteraction.RevealedHandChoice choice = gd.interaction.activeInteraction(PendingInteraction.RevealedHandChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choosableNames(choice)).containsExactly("Trained Armodon");
    }

    @Test
    @DisplayName("The entire hand is revealed before the caster chooses a card")
    void revealsHandBeforeCardChoice() {
        castLobotomyAt(List.of(new TrainedArmodon(), new Forest()));

        assertThat(gameLogContains("reveals their hand")).isTrue();
        assertThat(gd.gameLog.stream()
                .filter(entry -> entry.plainText().contains("reveals their hand"))
                .map(entry -> entry.plainText()))
                .anyMatch(text -> text.contains("Trained Armodon") && text.contains("Forest"));
    }

    @Test
    @DisplayName("The target reveals an all-basic-land hand even though no card can be chosen")
    void revealsHandWithNoChoosableCard() {
        castLobotomyAt(List.of(new Forest()));

        assertThat(gd.gameLog.stream()
                .filter(entry -> entry.plainText().contains("reveals their hand"))
                .map(entry -> entry.plainText()))
                .anyMatch(text -> text.contains("Forest"));
    }

    @Test
    @DisplayName("The caster can leave matching library cards unfound while exiling graveyard copies")
    void mayDeclineToFindLibraryCopies() {
        harness.setGraveyard(player2, List.of(new TrainedArmodon()));
        harness.setLibrary(player2, List.of(new TrainedArmodon(), new Forest()));
        castLobotomyAt(List.of(new TrainedArmodon()));

        chooseFromRevealedHand("Trained Armodon");

        assertThat(gd.interaction.activeInteraction()).isNotNull();
        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.playerDecks.get(player2.getId()))
                .anyMatch(card -> card.getName().equals("Trained Armodon"));
        harness.assertNotInGraveyard(player2, "Trained Armodon");
        assertThat(gd.getPlayerExiledCards(player2.getId()))
                .anyMatch(card -> card.getName().equals("Trained Armodon"));
    }

    private void castLobotomyAt(List<Card> targetHand) {
        harness.setHand(player2, targetHand);
        harness.setHand(player1, List.of(new Lobotomy()));
        harness.addMana(player1, ManaColor.BLUE, 1);
        harness.addMana(player1, ManaColor.BLACK, 1);
        harness.addMana(player1, ManaColor.COLORLESS, 2);

        harness.castAndResolveSorcery(player1, 0, player2.getId());
    }

    /** Answers the revealed-hand choice with the first choosable card of that name. */
    private void chooseFromRevealedHand(String name) {
        var choice = gd.interaction.activeInteraction(PendingInteraction.RevealedHandChoice.class);
        assertThat(choice).isNotNull();
        List<Card> hand = gd.playerHands.get(choice.targetPlayerId());
        harness.handleCardChosen(player1, choice.validIndices().stream()
                .filter(index -> hand.get(index).getName().equals(name))
                .findFirst().orElseThrow());
    }

    private List<String> choosableNames(PendingInteraction.RevealedHandChoice choice) {
        List<Card> hand = gd.playerHands.get(choice.targetPlayerId());
        return choice.validIndices().stream().map(index -> hand.get(index).getName()).distinct().toList();
    }

    @Test
    @DisplayName("Only the searcher is shown the searched library")
    void onlyTheSearcherIsShownTheSearchedLibrary() {
        harness.setLibrary(player2, List.of(new TrainedArmodon(), new StalkingStones()));
        castLobotomyAt(List.of(new TrainedArmodon(), new Forest()));
        harness.getConn1().clearMessages();
        harness.getConn2().clearMessages();

        chooseFromRevealedHand("Trained Armodon");

        assertThat(harness.getConn1().getMessagesContaining("MULTI_CARD_PICK")).isNotEmpty()
                .allSatisfy(prompt -> assertThat(prompt).contains("Stalking Stones", "Forest"));
        assertThat(harness.getConn2().getMessagesContaining("Stalking Stones")).isEmpty();
    }

    @Test
    @DisplayName("A library that can't be searched is neither shown nor offered")
    void doesNotShowALibraryThatCantBeSearched() {
        harness.addToBattlefield(player2, new MindlockOrb());
        TrainedArmodon libraryCopy = new TrainedArmodon();
        harness.setGraveyard(player2, List.of(new TrainedArmodon()));
        harness.setLibrary(player2, List.of(libraryCopy, new StalkingStones()));
        castLobotomyAt(List.of(new TrainedArmodon(), new Forest()));
        harness.getConn1().clearMessages();

        chooseFromRevealedHand("Trained Armodon");

        assertThat(harness.getConn1().getMessagesContaining("MULTI_CARD_PICK")).isNotEmpty()
                .allSatisfy(prompt -> assertThat(prompt)
                        .doesNotContain(libraryCopy.getId().toString(), "Stalking Stones"));
    }
}
