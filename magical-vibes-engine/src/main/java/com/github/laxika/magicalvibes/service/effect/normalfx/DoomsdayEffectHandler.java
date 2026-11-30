package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DoomsdayEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Holds the library cards the search can find and the graveyard as one pool and chooses five cards, or all available
 * cards if fewer remain. The rest, with whatever the search could not find in the library, are exiled and the chosen
 * cards are ordered on the library.
 * Subsequent spell effects resume after the choice and ordering finish.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DoomsdayEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final LibrarySearchSupport librarySearchSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DoomsdayEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        String controllerName = gameData.playerIdToName.get(controllerId);
        String cardName = entry.getCard().getName();

        // Combine the library cards the search can find and the graveyard into a single pool, held out of both zones.
        List<Card> pool = new ArrayList<>();
        List<Card> library = gameData.playerDecks.get(controllerId);
        // "Search your library and graveyard": the library search is begun, and recorded, whatever is chosen (CR
        // 701.23a). Doomsday has no shuffle, so a prevented one shuffles nothing and the graveyard is still searched.
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, false);
        if (library != null && begun != null) {
            // Under an opponent's Aven Mindcensor only its top cards can be found; the cards left in the library are
            // still among "the rest" the choice exiles (CR 701.23f).
            List<Card> searchable = begun.searchableCards(gameData);
            pool.addAll(searchable);
            library.removeAll(searchable);
        }
        List<Card> graveyard = gameData.playerGraveyards.get(controllerId);
        if (graveyard != null) {
            pool.addAll(graveyard);
            graveyard.clear();
        }

        if (pool.isEmpty()) {
            if (library != null) {
                library.forEach(card -> gameData.addToExile(controllerId, card));
                library.clear();
            }
            gameLogService.append(gameData, GameLog.text(controllerName + " has no cards in their library or graveyard (" + cardName + ")."));
            return;
        }

        int maxCount = Math.min(5, pool.size());
        interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.DoomsdayChoice(controllerId, pool, maxCount));

        log.info("Game {} - Awaiting {} to choose {} cards for {} (pool of {})",
                gameData.id, controllerName, maxCount, cardName, pool.size());
    }
}
