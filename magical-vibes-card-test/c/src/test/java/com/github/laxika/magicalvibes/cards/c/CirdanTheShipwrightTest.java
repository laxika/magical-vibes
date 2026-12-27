package com.github.laxika.magicalvibes.cards.c;

import org.junit.jupiter.api.DisplayName;
import com.github.laxika.magicalvibes.cards.a.Abundance;
import com.github.laxika.magicalvibes.cards.f.Forest;
import com.github.laxika.magicalvibes.cards.t.TrapTheTrespassers;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@CardUsed({CirdanTheShipwright.class, Forest.class, TrapTheTrespassers.class, Abundance.class})
class CirdanTheShipwrightTest extends BaseCardTest {

    @Test
    @DisplayName("Votes give draws, and a player with none may put a permanent card from their hand onto the battlefield")
    void votesGiveDrawsAndNoVotePlayersMayPutPermanentsFromHandOntoBattlefield() {
        Forest firstDraw = new Forest();
        Forest secondDraw = new Forest();
        Forest freePermanent = new Forest();
        harness.setLibrary(player1, List.of(firstDraw, secondDraw));
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(freePermanent));
        harness.enterBattlefieldAndReturn(player1, new CirdanTheShipwright());
        harness.passBothPriorities();

        voteFor(player1, player1);
        voteFor(player2, player1);

        PendingInteraction.HandCardPick handChoice = handChoice();
        assertThat(handChoice.playerId()).isEqualTo(player2.getId());
        assertThat(harness.offeredHandCardIds()).containsExactly(freePermanent.getId());

        harness.handleHandCardChosen(player2, freePermanent);

        assertThat(gd.playerHands.get(player1.getId())).containsExactly(firstDraw, secondDraw);
        assertThat(gd.playerHands.get(player2.getId())).isEmpty();
        assertThat(gd.playerBattlefields.get(player2.getId()))
                .extracting(permanent -> permanent.getCard().getId())
                .contains(freePermanent.getId());
    }

    @Test
    @DisplayName("The attack trigger holds the same secret vote")
    void attackTriggerAlsoUsesTheSecretVote() {
        Forest firstDraw = new Forest();
        Forest secondDraw = new Forest();
        harness.setLibrary(player1, List.of(firstDraw));
        harness.setLibrary(player2, List.of(secondDraw));
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());

        addCreatureReady(player1, new CirdanTheShipwright());
        declareAttackers(List.of(0));
        resolveAllTriggers();

        voteFor(player1, player1);
        voteFor(player2, player2);

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(firstDraw);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(secondDraw);
    }

    @Test
    @DisplayName("A player with no votes may put nothing onto the battlefield")
    void noVotePlayerMayDeclinePuttingAPermanentOntoTheBattlefield() {
        Forest permanent = new Forest();
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(permanent));
        harness.enterBattlefieldAndReturn(player1, new CirdanTheShipwright());
        harness.passBothPriorities();

        voteFor(player1, player1);
        voteFor(player2, player1);
        harness.handleCardChosen(player2, -1);

        assertThat(gd.playerHands.get(player2.getId())).containsExactly(permanent);
        assertThat(gd.playerBattlefields.get(player2.getId())).isEmpty();
        assertThat(gd.interaction.activeInteraction()).isNull();
    }

    @Test
    @DisplayName("Only permanent cards are offered to a player with no votes")
    void onlyPermanentCardsAreOfferedToTheNoVotePlayer() {
        Forest permanent = new Forest();
        TrapTheTrespassers instant = new TrapTheTrespassers();
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(instant, permanent));
        harness.enterBattlefieldAndReturn(player1, new CirdanTheShipwright());
        harness.passBothPriorities();

        voteFor(player1, player1);
        voteFor(player2, player1);

        assertThat(harness.offeredHandCardIds()).containsExactly(permanent.getId());
        harness.handleHandCardChosen(player2, permanent);
        assertThat(gd.playerHands.get(player2.getId())).containsExactly(instant);
    }

    @Test
    @DisplayName("Draws start with the active player, whoever controls Círdan")
    void drawsStartWithTheActivePlayerEvenWhenCirdanHasAnotherController() {
        harness.forceActivePlayer(player2);
        harness.setLibrary(player1, List.of(new Forest()));
        harness.setLibrary(player2, List.of(new Forest()));
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of());
        harness.enterBattlefieldAndReturn(player1, new CirdanTheShipwright());
        harness.passBothPriorities();

        voteFor(player1, player1);
        voteFor(player2, player2);

        assertThat(gd.gameLog.stream().map(GameLogEntry::plainText)
                .filter(text -> text.equals(player1.getUsername() + " draws a card.")
                        || text.equals(player2.getUsername() + " draws a card.")))
                .containsExactly(player2.getUsername() + " draws a card.",
                        player1.getUsername() + " draws a card.");
    }

    @Test
    @DisplayName("What replaces a draw is decided before a player with no votes chooses a permanent card")
    void drawReplacementDecisionsFinishBeforeTheNoVotePlayerChoosesAPermanent() {
        harness.addToBattlefield(player1, new Abundance());
        harness.setLibrary(player1, List.of(new Forest(), new Forest()));
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(new Forest()));
        harness.enterBattlefieldAndReturn(player1, new CirdanTheShipwright());
        harness.passBothPriorities();

        voteFor(player1, player1);
        voteFor(player2, player1);

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, false);
        harness.handleMayAbilityChosen(player1, false);
        assertThat(gd.playerHands.get(player1.getId())).hasSize(2);
        assertThat(handChoice().playerId()).isEqualTo(player2.getId());
        harness.handleCardChosen(player2, -1);
    }

    private PendingInteraction.HandCardPick handChoice() {
        PendingInteraction.HandCardPick choice =
                gd.interaction.activeInteraction(PendingInteraction.HandCardPick.class);
        assertThat(choice).isNotNull();
        return choice;
    }

    private void voteFor(Player voter, Player votedFor) {
        PendingInteraction.MultiPermanentChoice choice =
                gd.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        assertThat(choice).isNotNull();
        assertThat(choice.playerId()).isEqualTo(voter.getId());
        assertThat(choice.validPlayerIds()).contains(votedFor.getId());
        harness.handleMultiplePermanentsChosen(voter, List.of(votedFor.getId()));
    }
}
