package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.p.PlatinumAngel;
import com.github.laxika.magicalvibes.cards.t.TheWarDoctor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameLogEntry;
import com.github.laxika.magicalvibes.model.GameStatus;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.TurnStep;
import com.github.laxika.magicalvibes.testutil.BaseCardTest;
import com.github.laxika.magicalvibes.testutil.CardUsed;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

@CardUsed({AmuletOfQuoz.class, PlatinumAngel.class, TheWarDoctor.class})
class AmuletOfQuozTest extends BaseCardTest {

    /** Puts the Amulet onto player1's battlefield and moves the game to player1's upkeep. */
    private Permanent amuletInUpkeep() {
        Permanent amulet = harness.addToBattlefieldAndReturn(player1, new AmuletOfQuoz());
        advanceToUpkeep(player1);
        return amulet;
    }

    @Test
    @DisplayName("Anteing the top card moves it to the ante zone and no coin is flipped")
    void anteingMovesTopCardToAnteAndSkipsFlip() {
        Permanent amulet = amuletInUpkeep();
        AmuletOfQuoz topCard = new AmuletOfQuoz();
        harness.setLibrary(player2, List.of(topCard));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities(); // resolve ability -> ante prompt for player2

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerDecks.get(player2.getId())).isEmpty();
        assertThat(gd.getPlayerExiledCards(player2.getId())).isEmpty();
        assertThat(gd.antedCardIds).contains(topCard.getId());
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        assertThat(gameLogContains("coin flip")).isFalse();
        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(amulet);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(amulet.getCard());
    }

    @Test
    @DisplayName("Declining to ante flips a coin and exactly one of the two players loses the game")
    void decliningFlipsCoinAndSomeoneLoses() {
        amuletInUpkeep();
        AmuletOfQuoz topCard = new AmuletOfQuoz();
        harness.setLibrary(player2, List.of(topCard));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player2, false);

        // The library is untouched — declining antes nothing.
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(topCard);

        List<String> logs = gd.gameLog.stream().map(GameLogEntry::plainText).toList();
        assertThat(logs).anyMatch(l -> l.contains("coin flip for Amulet of Quoz"));
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);

        boolean controllerWonFlip = logs.stream().anyMatch(l -> l.contains(player1.getUsername() + " wins the coin flip"));
        String expectedLoser = controllerWonFlip ? player2.getUsername() : player1.getUsername();
        String expectedWinner = controllerWonFlip ? player1.getUsername() : player2.getUsername();
        assertThat(logs).anyMatch(l -> l.contains(expectedLoser + " loses the game from Amulet of Quoz"));
        assertThat(gd.playerIdToName.get(gd.winnerPlayerId)).isEqualTo(expectedWinner);
    }

    @Test
    @DisplayName("An opponent with an empty library can't ante, so the coin is flipped with no prompt")
    void emptyLibraryFlipsImmediately() {
        amuletInUpkeep();
        harness.setLibrary(player2, List.of());

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isNull();
        assertThat(gameLogContains("coin flip for Amulet of Quoz")).isTrue();
        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
    }

    @Test
    @DisplayName("The ability cannot be activated outside your upkeep")
    void cannotActivateOutsideUpkeep() {
        harness.addToBattlefield(player1, new AmuletOfQuoz());
        harness.forceActivePlayer(player1);
        harness.forceStep(TurnStep.PRECOMBAT_MAIN);
        harness.clearPriorityPassed();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("upkeep");
    }

    @Test
    @DisplayName("The ability cannot be activated during an opponent's upkeep")
    void cannotActivateDuringOpponentsUpkeep() {
        harness.addToBattlefield(player1, new AmuletOfQuoz());
        advanceToUpkeep(player2);

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("your upkeep");
    }

    @Test
    @DisplayName("The ability cannot be activated with a tapped Amulet")
    void cannotActivateTappedAmulet() {
        Permanent amulet = amuletInUpkeep();
        amulet.tap();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player2.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already tapped");
    }

    @Test
    @DisplayName("The ability cannot target the activating player")
    void cannotTargetSelf() {
        amuletInUpkeep();

        assertThatThrownBy(() -> harness.activateAbility(player1, 0, null, player1.getId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Target must be an opponent");
    }

    @Test
    @DisplayName("The Amulet is sacrificed as a cost before the opponent decides whether to ante")
    void sacrificeIsPaidBeforeOpponentDecides() {
        Permanent amulet = amuletInUpkeep();
        AmuletOfQuoz topCard = new AmuletOfQuoz();
        harness.setLibrary(player2, List.of(topCard));

        harness.activateAbility(player1, 0, null, player2.getId());

        assertThat(gd.playerBattlefields.get(player1.getId())).doesNotContain(amulet);
        assertThat(gd.playerGraveyards.get(player1.getId())).contains(amulet.getCard());
        assertThat(gd.stack).hasSize(1);
        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(topCard);
        assertThat(gd.antedCardIds).doesNotContain(topCard.getId());

        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.antedCardIds).contains(topCard.getId());
    }

    @Test
    @DisplayName("Anteing removes only the top card and keeps the rest of the library in order")
    void anteRemovesOnlyTopCardAndPreservesLibraryOrder() {
        amuletInUpkeep();
        AmuletOfQuoz topCard = new AmuletOfQuoz();
        AmuletOfQuoz secondCard = new AmuletOfQuoz();
        AmuletOfQuoz thirdCard = new AmuletOfQuoz();
        harness.setLibrary(player2, List.of(topCard, secondCard, thirdCard));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);

        assertThat(gd.playerDecks.get(player2.getId())).containsExactly(secondCard, thirdCard);
        assertThat(gd.antedCardIds).contains(topCard.getId())
                .doesNotContain(secondCard.getId(), thirdCard.getId());
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        assertThat(gameLogContains("coin flip")).isFalse();
    }

    @Test
    @DisplayName("The other player can activate their own Amulet during their upkeep")
    void otherPlayerCanActivateDuringTheirOwnUpkeep() {
        Permanent amulet = harness.addToBattlefieldAndReturn(player2, new AmuletOfQuoz());
        advanceToUpkeep(player2);
        AmuletOfQuoz topCard = new AmuletOfQuoz();
        harness.setLibrary(player1, List.of(topCard));

        harness.activateAbility(player2, 0, null, player1.getId());
        harness.passBothPriorities();

        assertThat(gd.interaction.activeInteraction()).isInstanceOf(PendingInteraction.MayAbilityChoice.class);
        harness.handleMayAbilityChosen(player1, true);

        assertThat(gd.playerDecks.get(player1.getId())).isEmpty();
        assertThat(gd.antedCardIds).contains(topCard.getId());
        assertThat(gd.playerGraveyards.get(player2.getId())).contains(amulet.getCard());
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        assertThat(gameLogContains("coin flip")).isFalse();
    }

    @Test
    @DisplayName("Anteing a card does not trigger abilities that watch for cards being exiled")
    void anteDoesNotTriggerAbilitiesForCardsBeingExiled() {
        amuletInUpkeep();
        Permanent doctor = harness.addToBattlefieldAndReturn(player1, new TheWarDoctor());
        AmuletOfQuoz topCard = new AmuletOfQuoz();
        harness.setLibrary(player2, List.of(topCard));

        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();
        harness.handleMayAbilityChosen(player2, true);
        resolveAllTriggers();

        assertThat(gd.antedCardIds).contains(topCard.getId());
        assertThat(doctor.getCounterCount(CounterType.TIME)).isZero();
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("After a declined ante the opponent loses on a won flip and the controller loses on a lost flip")
    void flipResultDecidesWhoLoses(boolean wonFlip) {
        amuletInUpkeep();
        harness.setLibrary(player2, List.of(new AmuletOfQuoz()));
        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        try (var coins = mockFlip(wonFlip)) {
            harness.handleMayAbilityChosen(player2, false);
        }

        assertThat(gd.status).isEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isEqualTo(wonFlip ? player1.getId() : player2.getId());
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("A player who can't lose the game survives losing to the coin flip")
    void playerWhoCantLoseSurvivesFlip(boolean wonFlip) {
        amuletInUpkeep();
        harness.addToBattlefield(wonFlip ? player2 : player1, new PlatinumAngel());
        harness.setLibrary(player2, List.of(new AmuletOfQuoz()));
        harness.activateAbility(player1, 0, null, player2.getId());
        harness.passBothPriorities();

        try (var coins = mockFlip(wonFlip)) {
            harness.handleMayAbilityChosen(player2, false);
        }

        assertThat(gameLogContains(wonFlip ? "wins the coin flip for Amulet of Quoz"
                : "loses the coin flip for Amulet of Quoz")).isTrue();
        assertThat(gd.status).isNotEqualTo(GameStatus.FINISHED);
        assertThat(gd.winnerPlayerId).isNull();
    }

    /** Makes every coin flip come up heads (won) or tails (lost) until the returned mock is closed. */
    private MockedStatic<ThreadLocalRandom> mockFlip(boolean heads) {
        ThreadLocalRandom random = mock(ThreadLocalRandom.class);
        when(random.nextBoolean()).thenReturn(heads);
        MockedStatic<ThreadLocalRandom> coins = mockStatic(ThreadLocalRandom.class);
        coins.when(ThreadLocalRandom::current).thenReturn(random);
        return coins;
    }
}
