package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.PendingSphinxAmbassadorChoice;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.SphinxAmbassadorEffect;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Resolves Sphinx Ambassador's trigger: its controller searches the damaged player's library for a card, that player
 * names a card, then shuffles. Whether the search can happen is judged for that library (an Ob Nixilis-style "their
 * library" record is not made: it is not the searcher's own), and a prevented search shuffles only in the naming step.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SphinxAmbassadorEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final LibrarySearchSupport librarySearchSupport;
    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return SphinxAmbassadorEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        doResolve(gameData, entry);
    }

    private void doResolve(GameData gameData, StackEntry entry) {
        UUID controllerId = entry.getControllerId();
        UUID targetPlayerId = entry.getTargetId();

        String controllerName = gameData.playerIdToName.get(controllerId);
        String targetName = gameData.playerIdToName.get(targetPlayerId);

        // The searched library is the damaged player's; "then that player shuffles" is the name choice's later step.
        LibrarySearchSupport.BegunSearch begun =
                librarySearchSupport.beginSearch(gameData, controllerId, targetPlayerId, false);
        if (begun == null) {
            gameLogService.append(gameData, GameLog.text(controllerName + " can't search " + targetName + "'s library."));
            beginCardNameChoiceWithoutSearch(gameData, entry, controllerId, targetPlayerId);
            return;
        }

        List<Card> deck = gameData.playerDecks.get(targetPlayerId);
        if (deck == null || deck.isEmpty()) {
            String logMsg = controllerName + " searches " + targetName + "'s library but it is empty.";
            gameLogService.append(gameData, GameLog.text(logMsg));
            beginCardNameChoiceWithoutSearch(gameData, entry, controllerId, targetPlayerId);
            return;
        }

        List<Card> allCards = new ArrayList<>(begun.searchableCards(gameData));

        // Store the source card for the may ability description later
        gameData.queueInteraction(new PendingSphinxAmbassadorChoice(
                null, controllerId, targetPlayerId, entry.getCard()));

        String prompt = "Search " + targetName + "'s library for a card.";
        librarySearchSupport.sendLibrarySearchToPlayer(gameData, begun, LibrarySearchParams.builder(controllerId, allCards)
                .targetPlayerId(targetPlayerId)
                .destination(LibrarySearchDestination.SPHINX_AMBASSADOR)
                .shuffleAfterSelection(false)
                .build(), prompt, false, controllerName + " searches " + targetName + "'s library.");

        log.info("Game {} - {} searching {}'s library for Sphinx Ambassador ({} cards in library)",
                gameData.id, controllerName, targetName, allCards.size());
    }

    /**
     * The naming and shuffling still happen when no search can take place: the damaged player still
     * chooses a card name, and nothing is put onto the battlefield.
     */
    private void beginCardNameChoiceWithoutSearch(GameData gameData, StackEntry entry,
                                                  UUID controllerId, UUID targetPlayerId) {
        gameData.queueInteraction(new PendingSphinxAmbassadorChoice(
                null, controllerId, targetPlayerId, entry.getCard()));
        playerInputService.beginSphinxAmbassadorCardNameChoice(gameData, targetPlayerId, controllerId);
    }
}
