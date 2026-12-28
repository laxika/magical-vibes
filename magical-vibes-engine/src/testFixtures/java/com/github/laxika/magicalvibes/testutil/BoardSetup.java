package com.github.laxika.magicalvibes.testutil;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.TurnStep;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Puts a game into the position a test starts from by writing to its {@link GameData}: no event is emitted and nothing
 * triggers. It needs no service, so it works on a game of {@link GameTestHarness} and on one of a running server alike.
 */
public final class BoardSetup {

    private final GameData gameData;

    public BoardSetup(GameData gameData) {
        this.gameData = gameData;
    }

    public void setHand(Player player, List<Card> cards) {
        gameData.playerHands.put(player.getId(), new ArrayList<>(cards));
        markUnownedCardsAsStartingDeckCards(player, cards);
    }

    public void setLibrary(Player player, List<? extends Card> cards) {
        gameData.playerDecks.put(player.getId(), new ArrayList<>(cards));
        markUnownedCardsAsStartingDeckCards(player, cards);
    }

    private void markUnownedCardsAsStartingDeckCards(Player player, List<? extends Card> cards) {
        Set<UUID> startingDeckCardIds = gameData.startingDeckCardIds.computeIfAbsent(
                player.getId(), ignored -> ConcurrentHashMap.newKeySet());
        cards.stream()
                .filter(card -> card.getOwnerId() == null)
                .map(Card::getId)
                .forEach(startingDeckCardIds::add);
    }

    /** Adds {@code card} to the battlefield as a permanent that came under {@code player}'s control this turn. */
    public Permanent addToBattlefield(Player player, Card card) {
        Permanent permanent = new Permanent(card);
        gameData.playerBattlefields.get(player.getId()).add(permanent);
        return permanent;
    }

    public void setGraveyard(Player player, List<Card> cards) {
        gameData.playerGraveyards.put(player.getId(), new ArrayList<>(cards));
    }

    /** Adds {@code cards} to those {@code player} owns in exile. */
    public void setExile(Player player, List<Card> cards) {
        for (Card card : cards) {
            gameData.addToExile(player.getId(), card);
        }
    }

    public void setLife(Player player, int life) {
        gameData.playerLifeTotals.put(player.getId(), life);
    }

    /** Makes it {@code player}'s turn, and {@code player} the one who took the first turn. */
    public void forceActivePlayer(Player player) {
        gameData.activePlayerId = player.getId();
        gameData.startingPlayerId = player.getId();
    }

    public void forceStep(TurnStep step) {
        gameData.currentStep = step;
        if (step == TurnStep.DECLARE_BLOCKERS) {
            gameData.combatRecords.declareBlockersStep = true;
        }
    }

    /** Gives the active player priority, with nobody having passed. */
    public void clearPriorityPassed() {
        gameData.resetPriorityToActivePlayer();
    }
}
