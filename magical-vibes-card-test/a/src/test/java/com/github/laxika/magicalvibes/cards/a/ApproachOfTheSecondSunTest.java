package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.c.Cancel;
import com.github.laxika.magicalvibes.cards.h.HazeOfPollen;
import com.github.laxika.magicalvibes.cards.n.NefariousLich;
import com.github.laxika.magicalvibes.cards.r.Recoup;
import com.github.laxika.magicalvibes.cards.s.SenTriplets;
import com.github.laxika.magicalvibes.cards.s.SwarmIntelligence;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static com.github.laxika.magicalvibes.testutil.TurnHistoryFixtures.castEarlierThisTurn;

@CardUsed({ApproachOfTheSecondSun.class, HazeOfPollen.class})
class ApproachOfTheSecondSunTest extends BaseCardTest {

    @Test
    @DisplayName("First cast: gains 7 life and goes seventh from the top of the library")
    void firstCastGainsLifeAndTucksSeventhFromTop() {
        ApproachOfTheSecondSun approach = new ApproachOfTheSecondSun();
        // Six filler cards so "seventh from the top" is a real position.
        harness.setLibrary(player1, List.of(new HazeOfPollen(), new HazeOfPollen(), new HazeOfPollen(),
                new HazeOfPollen(), new HazeOfPollen(), new HazeOfPollen()));

        int lifeBefore = gd.getLife(player1.getId());
        harness.castFromHand(player1, approach, "{6}{W}");
        harness.passBothPriorities();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        assertThat(gd.getLife(player1.getId())).isEqualTo(lifeBefore + 7);

        List<Card> library = gd.playerDecks.get(player1.getId());
        assertThat(library).hasSize(7);
        assertThat(library.get(6)).isSameAs(approach);
    }

    @Test
    @DisplayName("Wins the game when casting a second same-named spell from hand this game")
    void secondCastFromHandWinsGame() {
        // A prior Approach was cast earlier this game.
        castEarlierThisTurn(gd, player1.getId(), new ApproachOfTheSecondSun());

        harness.castFromHand(player1, new ApproachOfTheSecondSun(), "{6}{W}");
        harness.passBothPriorities();

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("A single Approach cast this game does not win even from hand")
    void singleCastDoesNotWin() {
        harness.setLibrary(player1, List.of(new HazeOfPollen()));

        harness.castFromHand(player1, new ApproachOfTheSecondSun(), "{6}{W}");
        harness.passBothPriorities();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("With an empty library, it becomes the only card there and gains 7 life")
    void emptyLibraryReceivesApproachOnTopAndGainsLife() {
        ApproachOfTheSecondSun approach = new ApproachOfTheSecondSun();
        harness.setLibrary(player1, List.of());
        harness.setLife(player1, 20);

        harness.castFromHand(player1, approach, "{6}{W}");
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(approach);
        harness.assertLife(player1, 27);
        harness.assertNotInGraveyard(player1, "Approach of the Second Sun");
    }

    @Test
    @DisplayName("With fewer than six cards in the library, it goes on the bottom")
    void shortLibraryReceivesApproachOnBottom() {
        Card filler = new HazeOfPollen();
        ApproachOfTheSecondSun approach = new ApproachOfTheSecondSun();
        harness.setLibrary(player1, List.of(filler));
        harness.setLife(player1, 20);

        harness.castFromHand(player1, approach, "{6}{W}");
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(filler, approach);
        harness.assertLife(player1, 27);
    }

    @Test
    @DisplayName("In a longer library, it goes under the top six cards and above the rest")
    void longerLibraryPreservesCardsBelowSeventhPosition() {
        List<Card> fillers = List.of(new HazeOfPollen(), new HazeOfPollen(), new HazeOfPollen(),
                new HazeOfPollen(), new HazeOfPollen(), new HazeOfPollen(), new HazeOfPollen());
        ApproachOfTheSecondSun approach = new ApproachOfTheSecondSun();
        harness.setLibrary(player1, fillers);

        harness.castFromHand(player1, approach, "{6}{W}");
        harness.passBothPriorities();

        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(
                fillers.get(0), fillers.get(1), fillers.get(2), fillers.get(3),
                fillers.get(4), fillers.get(5), approach, fillers.get(6));
    }

    @Test
    @DisplayName("An opponent's earlier Approach does not count as another one you've cast")
    void opponentsPriorCastDoesNotSatisfyWinCondition() {
        castEarlierThisTurn(gd, player2.getId(), new ApproachOfTheSecondSun());
        harness.setLife(player1, 20);

        harness.castFromHand(player1, new ApproachOfTheSecondSun(), "{6}{W}");
        harness.passBothPriorities();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        harness.assertLife(player1, 27);
    }

    @Test
    @CardUsed({Cancel.class})
    @DisplayName("A countered first Approach still counts, so the second one wins")
    void counteredFirstCastStillCountsForWinningSecondCast() {
        ApproachOfTheSecondSun first = new ApproachOfTheSecondSun();
        harness.castFromHand(player1, first, "{6}{W}");
        harness.setHand(player2, List.of(new Cancel()));
        harness.addMana(player2, ManaColor.BLUE, 3);
        harness.castInstant(player2, 0, first.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Approach of the Second Sun");

        harness.castFromHand(player1, new ApproachOfTheSecondSun(), "{6}{W}");
        harness.passBothPriorities();

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("A second Approach cast from exile does not win the game")
    void castFromExileCannotWinEvenAfterPriorCast() {
        castEarlierThisTurn(gd, player1.getId(), new ApproachOfTheSecondSun());
        ApproachOfTheSecondSun exiled = new ApproachOfTheSecondSun();
        harness.setExile(player1, List.of(exiled));
        gd.grantExilePlayPermission(exiled.getId(), player1.getId(), Duration.PERMANENT);
        harness.addMana(player1, ManaColor.WHITE, 7);
        harness.setLibrary(player1, List.of());
        harness.setLife(player1, 20);

        harness.castFromExile(player1, exiled.getId());
        harness.passBothPriorities();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        harness.assertLife(player1, 27);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(exiled);
    }

    @Test
    @DisplayName("A first Approach cast from exile counts when the second is cast from hand")
    void firstCastFromExileCountsForLaterCastFromHand() {
        ApproachOfTheSecondSun exiled = new ApproachOfTheSecondSun();
        harness.setExile(player1, List.of(exiled));
        gd.grantExilePlayPermission(exiled.getId(), player1.getId(), Duration.PERMANENT);
        harness.addMana(player1, ManaColor.WHITE, 7);

        harness.castFromExile(player1, exiled.getId());
        harness.passBothPriorities();
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);

        harness.castFromHand(player1, new ApproachOfTheSecondSun(), "{6}{W}");
        harness.passBothPriorities();

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @DisplayName("Drawing and recasting the same Approach card wins the game")
    void drawingAndRecastingSamePhysicalCardWins() {
        ApproachOfTheSecondSun approach = new ApproachOfTheSecondSun();
        harness.setLibrary(player1, List.of());
        harness.castFromHand(player1, approach, "{6}{W}");
        harness.passBothPriorities();
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);

        harness.inMutationScope(() -> harness.getDrawService().resolveDrawCard(gd, player1.getId()));
        harness.addMana(player1, ManaColor.WHITE, 7);
        harness.castSorcery(player1, 0, 0);
        harness.passBothPriorities();

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(player1.getId());
    }

    @Test
    @CardUsed({SwarmIntelligence.class})
    @DisplayName("A copy of the first Approach isn't cast, so neither it nor the original wins")
    void copyingFirstCastDoesNotCountAsAnotherCast() {
        harness.addToBattlefield(player1, new SwarmIntelligence());
        harness.setLibrary(player1, List.of());
        harness.setLife(player1, 20);
        ApproachOfTheSecondSun approach = new ApproachOfTheSecondSun();

        harness.castFromHand(player1, approach, "{6}{W}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        harness.assertLife(player1, 27);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();

        harness.passBothPriorities();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        harness.assertLife(player1, 34);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(approach);
    }

    @Test
    @CardUsed({SwarmIntelligence.class, Cancel.class})
    @DisplayName("A copy of the second Approach does not win when the original is countered")
    void copyOfSecondCastCannotWinWhenOriginalIsCountered() {
        castEarlierThisTurn(gd, player1.getId(), new ApproachOfTheSecondSun());
        harness.addToBattlefield(player1, new SwarmIntelligence());
        harness.setLibrary(player1, List.of());
        harness.setLife(player1, 20);
        ApproachOfTheSecondSun approach = new ApproachOfTheSecondSun();
        harness.castFromHand(player1, approach, "{6}{W}");
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player1, true);
        harness.passBothPriorities();

        harness.setHand(player2, List.of(new Cancel()));
        harness.addMana(player2, ManaColor.BLUE, 3);
        harness.castInstant(player2, 0, approach.getId());
        harness.passBothPriorities();
        harness.assertInGraveyard(player1, "Approach of the Second Sun");
        harness.passBothPriorities();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        harness.assertLife(player1, 27);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
    }

    @Test
    @CardUsed({NefariousLich.class})
    @DisplayName("It enters the library before the life gain, so seven replacement draws reach it")
    void approachEntersLibraryBeforeLifeGainIsReplacedWithSevenDraws() {
        harness.addToBattlefield(player1, new NefariousLich());
        List<Card> fillers = List.of(new HazeOfPollen(), new HazeOfPollen(), new HazeOfPollen(),
                new HazeOfPollen(), new HazeOfPollen(), new HazeOfPollen(), new HazeOfPollen());
        harness.setLibrary(player1, fillers);
        harness.setLife(player1, 20);
        ApproachOfTheSecondSun approach = new ApproachOfTheSecondSun();

        harness.castFromHand(player1, approach, "{6}{W}");
        harness.passBothPriorities();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        harness.assertLife(player1, 20);
        assertThat(gd.playerHands.get(player1.getId())).containsExactly(
                fillers.get(0), fillers.get(1), fillers.get(2), fillers.get(3),
                fillers.get(4), fillers.get(5), approach);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(fillers.get(6));
    }

    @Test
    @CardUsed({Recoup.class})
    @DisplayName("Cast with flashback, it is exiled instead of going into the library and still gains 7 life")
    void flashbackCastIsExiledInsteadOfPutIntoLibrary() {
        ApproachOfTheSecondSun approach = new ApproachOfTheSecondSun();
        harness.setGraveyard(player1, List.of(approach));
        harness.setLibrary(player1, List.of());
        harness.setLife(player1, 20);
        harness.setHand(player1, List.of(new Recoup()));
        harness.addMana(player1, ManaColor.RED, 2);
        harness.castAndResolveSorcery(player1, 0, approach.getId());

        harness.addMana(player1, ManaColor.WHITE, 7);
        harness.castFlashback(player1, 0);
        harness.passBothPriorities();

        harness.assertLife(player1, 27);
        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player1.getId())).contains(approach);
    }

    @Test
    @CardUsed({SenTriplets.class})
    @DisplayName("A second Approach cast from an opponent's hand does not win the game")
    void castFromOpponentsHandDoesNotWin() {
        ApproachOfTheSecondSun approach = new ApproachOfTheSecondSun();
        harness.setHand(player1, List.of());
        harness.setHand(player2, List.of(approach));
        harness.setLibrary(player2, List.of());
        harness.addToBattlefield(player1, new SenTriplets());
        advanceToUpkeep(player1);
        harness.handlePermanentChosen(player1, player2.getId());
        harness.passBothPriorities();
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        castEarlierThisTurn(gd, player1.getId(), new ApproachOfTheSecondSun());
        harness.setLife(player1, 20);
        harness.addMana(player1, ManaColor.WHITE, 7);

        gs.playFromHandOf(gd, player1, player2.getId(), () -> harness.castSorcery(player1, 0, 0));
        harness.passBothPriorities();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        harness.assertLife(player1, 27);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(approach);
    }

    @Test
    @CardUsed({Aethersnatch.class})
    @DisplayName("Gaining control of an opponent's Approach does not win for a player who cast two others")
    void gainingControlOfOpponentsApproachDoesNotWin() {
        castEarlierThisTurn(gd, player2.getId(), new ApproachOfTheSecondSun());
        castEarlierThisTurn(gd, player2.getId(), new ApproachOfTheSecondSun());
        ApproachOfTheSecondSun approach = new ApproachOfTheSecondSun();
        harness.setLibrary(player1, List.of());
        harness.setLife(player1, 20);
        harness.setLife(player2, 20);
        harness.setHand(player2, List.of(new Aethersnatch()));
        harness.addMana(player2, ManaColor.BLUE, 6);

        harness.castFromHand(player1, approach, "{6}{W}");
        harness.passPriority(player1);
        harness.castAndResolveInstant(player2, 0, approach.getId());
        harness.passBothPriorities();

        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        harness.assertLife(player1, 20);
        harness.assertLife(player2, 27);
        assertThat(gd.playerDecks.get(player1.getId())).containsExactly(approach);
    }
}
