package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.g.GrizzlyBears;
import com.github.laxika.magicalvibes.cards.h.Harrow;
import com.github.laxika.magicalvibes.cards.l.LightningBolt;
import com.github.laxika.magicalvibes.cards.l.LlanowarElves;
import com.github.laxika.magicalvibes.cards.v.Vandalblast;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.rules.LibraryHistory;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({YennettCrypticSovereign.class, LlanowarElves.class, GrizzlyBears.class, Forest.class,
        Vandalblast.class, Harrow.class, LightningBolt.class})
class YennettCrypticSovereignTest extends BaseCardTest {

    @Test
    @DisplayName("An odd mana value card is offered and cast for free, and no card is drawn")
    void attacksOfferOddManaValueCardForFreeCast() {
        LlanowarElves topCard = new LlanowarElves();
        harness.setLibrary(player1, List.of(topCard));
        addReadyYennett();

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNotNull();
        harness.handleCardChosen(player1, 0);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
        harness.passBothPriorities();

        harness.assertOnBattlefield(player1, "Llanowar Elves");
        assertThat(gd.playerManaPools.get(player1.getId()).getTotal()).isZero();
    }

    @Test
    @DisplayName("A targeted odd spell cast after its target is chosen counts as cast, so no card is drawn")
    void targetedOddSpellCastDrawsNothing() {
        LightningBolt topCard = new LightningBolt();
        harness.setLibrary(player1, List.of(topCard, new Forest()));
        addReadyYennett();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleCardChosen(player1, 0);
        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.PermanentChoice.class);
        harness.handlePermanentChosen(player1, player2.getId());

        assertThat(gd.stack).anyMatch(entry -> entry.getCard() == topCard
                && player2.getId().equals(entry.getTargetId()));
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isZero();
    }

    @Test
    @DisplayName("An even mana value card isn't offered and is drawn")
    void evenManaValueCardIsDrawn() {
        GrizzlyBears topCard = new GrizzlyBears();
        harness.setLibrary(player1, List.of(topCard, new Forest()));
        addReadyYennett();

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();
        assertThat(gd.playerHands.get(player1.getId())).contains(topCard);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("Declining to cast the odd mana value card draws it")
    void decliningOddManaValueCardDrawsIt() {
        LlanowarElves topCard = new LlanowarElves();
        harness.setLibrary(player1, List.of(topCard, new Forest()));
        addReadyYennett();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        harness.handleCardChosen(player1, -1);

        assertThat(gd.playerHands.get(player1.getId())).contains(topCard);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("A land is drawn rather than played")
    void landIsDrawnRatherThanPlayed() {
        Forest topCard = new Forest();
        harness.setLibrary(player1, List.of(topCard, new Forest()));
        addReadyYennett();

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.playerHands.get(player1.getId())).contains(topCard);
        harness.assertNotOnBattlefield(player1, "Forest");
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("With an empty library nothing is cast, so the draw is attempted and loses the game")
    void emptyLibraryStillAttemptsDrawAndCausesLoss() {
        harness.setLibrary(player1, List.of());
        addReadyYennett();

        declareAttackers(List.of(0));
        harness.passBothPriorities();

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player2.getId());
    }

    @Test
    @DisplayName("An odd spell with no legal target can't be cast and is drawn")
    void oddSpellWithoutLegalTargetsIsDrawn() {
        Vandalblast topCard = new Vandalblast();
        harness.setLibrary(player1, List.of(topCard, new Forest()));
        addReadyYennett();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();

        assertThat(gd.playerHands.get(player1.getId())).contains(topCard);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isEqualTo(1);
    }

    @Test
    @DisplayName("An odd spell whose additional cost can't be paid is drawn")
    void oddSpellWithUnpayableAdditionalCostIsDrawn() {
        Harrow topCard = new Harrow();
        harness.setLibrary(player1, List.of(topCard, new Forest()));
        addReadyYennett();

        declareAttackers(List.of(0));
        harness.passBothPriorities();
        assertThat(gd.interaction.activeInteraction(PendingInteraction.LibrarySearch.class)).isNull();

        assertThat(gd.stack).noneMatch(entry -> entry.getCard() == topCard);
        assertThat(gd.playerHands.get(player1.getId())).contains(topCard);
        assertThat(LibraryHistory.cardsDrawn(gd.turnHistory(), player1.getId())).isEqualTo(1);
    }

    private void addReadyYennett() {
        addCreatureReady(player1, new YennettCrypticSovereign());
    }
}
