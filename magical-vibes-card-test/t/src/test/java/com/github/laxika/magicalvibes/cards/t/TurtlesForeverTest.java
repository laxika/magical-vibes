package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.a.ArvadTheCursed;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.k.KamahlPitFighter;
import com.github.laxika.magicalvibes.cards.k.KokushoTheEveningStar;
import com.github.laxika.magicalvibes.cards.o.OppositionAgent;
import com.github.laxika.magicalvibes.cards.s.SqueeTheImmortal;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.d.DonatelloGadgetMaster;
import com.github.laxika.magicalvibes.cards.l.LeonardoBigBrother;
import com.github.laxika.magicalvibes.cards.m.MichelangeloGameMaster;
import com.github.laxika.magicalvibes.cards.r.RaphaelMostAttitude;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import com.github.laxika.magicalvibes.testutil.ExilePlayPermissions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@CardUsed({TurtlesForever.class, ArvadTheCursed.class, GrizzlyBears.class,
        KamahlPitFighter.class, KokushoTheEveningStar.class, SqueeTheImmortal.class,
        LeonardoBigBrother.class, DonatelloGadgetMaster.class, MichelangeloGameMaster.class, RaphaelMostAttitude.class})
class TurtlesForeverTest extends BaseCardTest {

    @Test
    @DisplayName("Searches the library and sideboard, then puts the opponent's two choices into hand")
    void searchesLibraryAndSideboard() {
        Card arvad = new ArvadTheCursed();
        Card kamahl = new KamahlPitFighter();
        Card kokusho = new KokushoTheEveningStar();
        Card squee = new SqueeTheImmortal();
        Card ineligible = new GrizzlyBears();
        harness.setLibrary(player1, List.of(ineligible, arvad, kamahl, kokusho));
        setSideboard(squee);
        castSpell();

        PendingInteraction.CardPick search =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(search).isNotNull();
        assertThat(search.cards()).containsExactly(arvad, kamahl, kokusho, squee);

        harness.handleMultipleCardsChosen(player1, search.validCardIds());
        PendingInteraction.CardPick opponentChoice =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThat(opponentChoice).isNotNull();
        assertThat(opponentChoice.playerId()).isEqualTo(player2.getId());

        harness.handleMultipleCardsChosen(player2, List.of(arvad.getId(), squee.getId()));

        assertThat(gd.playerHands.get(player1.getId())).contains(arvad, squee);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(ineligible, kamahl, kokusho);
        assertThat(gd.playerSideboards.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Turtles Forever");
    }

    @Test
    @DisplayName("With two opponents, the caster chooses after the reveal which opponent chooses two cards")
    void casterChoosesTheOpponentAfterTheReveal() {
        Player player3 = harness.addOpponent("Charlie");
        Card arvad = new ArvadTheCursed();
        Card kamahl = new KamahlPitFighter();
        Card kokusho = new KokushoTheEveningStar();
        Card squee = new SqueeTheImmortal();
        harness.setLibrary(player1, List.of(arvad, kamahl, kokusho, squee));
        castSpell();

        harness.handleMultipleCardsChosen(player1, gd.interaction.activeInteraction(
                PendingInteraction.CardPick.class).validCardIds());

        PendingInteraction.PermanentChoice opponentChoice =
                gd.interaction.activeInteraction(PendingInteraction.PermanentChoice.class);
        assertThat(opponentChoice.playerId()).isEqualTo(player1.getId());
        assertThat(opponentChoice.validPlayerIds()).containsExactlyInAnyOrder(player2.getId(), player3.getId());
        harness.handlePermanentChosen(player1, player3.getId());

        assertThat(gd.interaction.activeInteraction(
                PendingInteraction.CardPick.class).playerId())
                .isEqualTo(player3.getId());
        harness.handleMultipleCardsChosen(player3, List.of(arvad.getId(), squee.getId()));

        assertThat(gd.playerHands.get(player1.getId())).contains(arvad, squee);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(kamahl, kokusho);
    }

    @Test
    @DisplayName("Cannot find four differently named legendary creatures when fewer are available")
    void fewerThanFourDifferentNamesFindsNothing() {
        Card arvad = new ArvadTheCursed();
        Card duplicateArvad = new ArvadTheCursed();
        Card kokusho = new KokushoTheEveningStar();
        Card ineligible = new GrizzlyBears();
        harness.setLibrary(player1, List.of(arvad, duplicateArvad, kokusho, ineligible));
        castSpell();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerDecks.get(player1.getId()))
                .containsExactlyInAnyOrder(arvad, duplicateArvad, kokusho, ineligible);
        harness.assertInGraveyard(player1, "Turtles Forever");
    }

    @Test
    @DisplayName("Requires four different names and then exactly two opponent choices")
    void validatesBothSelections() {
        Card arvad = new ArvadTheCursed();
        Card duplicateArvad = new ArvadTheCursed();
        Card kamahl = new KamahlPitFighter();
        Card kokusho = new KokushoTheEveningStar();
        Card squee = new SqueeTheImmortal();
        harness.setLibrary(player1, List.of(arvad, duplicateArvad, kamahl, kokusho, squee));
        castSpell();

        PendingInteraction.CardPick search =
                gd.interaction.activeInteraction(PendingInteraction.CardPick.class);
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player1,
                List.of(arvad.getId(), duplicateArvad.getId(), kamahl.getId(), kokusho.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("different names");
        assertThat(gd.interaction.activeInteraction()).isSameAs(search);

        harness.handleMultipleCardsChosen(player1,
                List.of(arvad.getId(), kamahl.getId(), kokusho.getId(), squee.getId()));
        assertThatThrownBy(() -> harness.handleMultipleCardsChosen(player2, List.of(arvad.getId())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("exactly 2");
        assertThat(gd.interaction.activeInteraction(PendingInteraction.CardPick.class))
                .isNotNull();
    }

    @Test
    @CardUsed({TurtlesForever.class, LeonardoBigBrother.class, DonatelloGadgetMaster.class,
            MichelangeloGameMaster.class, RaphaelMostAttitude.class})
    @DisplayName("May find no cards in a library search even when four eligible names exist")
    void mayFailToFindWithFourEligibleNames() {
        List<Card> cards = List.of(new LeonardoBigBrother(), new DonatelloGadgetMaster(),
                new MichelangeloGameMaster(), new RaphaelMostAttitude());
        harness.setLibrary(player1, cards);
        castSpell();

        harness.handleMultipleCardsChosen(player1, List.of());

        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrderElementsOf(cards);
        assertThat(gd.playerHands.get(player1.getId())).doesNotContainAnyElementsOf(cards);
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Turtles Forever");
    }

    @Test
    @CardUsed({TurtlesForever.class, LeonardoBigBrother.class, DonatelloGadgetMaster.class,
            MichelangeloGameMaster.class, RaphaelMostAttitude.class})
    @DisplayName("Unchosen cards from outside the game are shuffled into the library")
    void searchesOnlySideboardAndShufflesUnchosenCardsIntoLibrary() {
        Card leonardo = new LeonardoBigBrother();
        Card donatello = new DonatelloGadgetMaster();
        Card michelangelo = new MichelangeloGameMaster();
        Card raphael = new RaphaelMostAttitude();
        harness.setLibrary(player1, List.of());
        setSideboard(leonardo, donatello, michelangelo, raphael);
        castSpell();

        harness.handleMultipleCardsChosen(player1,
                List.of(leonardo.getId(), donatello.getId(), michelangelo.getId(), raphael.getId()));
        harness.handleMultipleCardsChosen(player2, List.of(leonardo.getId(), donatello.getId()));

        assertThat(gd.playerHands.get(player1.getId())).containsExactlyInAnyOrder(leonardo, donatello);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactlyInAnyOrder(michelangelo, raphael);
        assertThat(gd.playerSideboards.get(player1.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
        harness.assertInGraveyard(player1, "Turtles Forever");
    }

    private void castSpell() {
        harness.castFromHand(player1, new TurtlesForever(), "{3}{W}");
        harness.passBothPriorities();
    }

    private void setSideboard(Card... cards) {
        gd.playerSideboards.put(player1.getId(), new ArrayList<>(List.of(cards)));
    }

    @Test
    @CardUsed(OppositionAgent.class)
    @DisplayName("Under Opposition Agent its controller finds the cards of both places, which are exiled for them")
    void oppositionAgentExilesTheFoundCards() {
        Card arvad = new ArvadTheCursed();
        Card kamahl = new KamahlPitFighter();
        Card kokusho = new KokushoTheEveningStar();
        Card squee = new SqueeTheImmortal();
        harness.setLibrary(player1, List.of(arvad, kamahl, kokusho));
        setSideboard(squee);
        harness.addToBattlefield(player2, new OppositionAgent());
        castSpell();

        assertThat(gd.interaction.activeInteraction().decidingPlayerId()).isEqualTo(player2.getId());
        List<Card> found = List.of(arvad, kamahl, kokusho, squee);
        harness.handleMultipleCardsChosen(player2, found.stream().map(Card::getId).toList());

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.getPlayerExiledCards(player1.getId())).containsAll(found);
        assertThat(found).allSatisfy(card ->
                assertThat(ExilePlayPermissions.holder(gd, card.getId())).isEqualTo(player2.getId()));
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.playerSideboards.get(player1.getId())).isEmpty();
    }
}
