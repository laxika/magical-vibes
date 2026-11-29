package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EcologicalAppreciationEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Resolves Ecological Appreciation's X-limited creature search. */
@Slf4j
@Component
@RequiredArgsConstructor
public class EcologicalAppreciationEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final LibrarySearchSupport librarySearchSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EcologicalAppreciationEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        int maxManaValue = entry.getXValue();
        // A prevented library search leaves the graveyard to search; its shuffle is done by beginSearch.
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, true);
        boolean librarySearchPrevented = begun == null;

        List<Card> pool = new ArrayList<>();
        if (begun != null) {
            addMatchingCards(gameData, pool, begun.searchableCards(gameData), maxManaValue);
        }
        addMatchingCards(gameData, pool, gameData.playerGraveyards.get(controllerId), maxManaValue);

        if (pool.isEmpty()) {
            String message = gameData.playerIdToName.get(controllerId)
                    + " finds no qualifying creature cards for Ecological Appreciation.";
            if (begun != null) {
                librarySearchSupport.endSearch(gameData, begun, true, message);
            } else {
                gameLogService.append(gameData, GameLog.text(message));
            }
            return;
        }

        interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.EcologicalAppreciationSearchChoice(
                        controllerId, pool, maxManaValue,
                        librarySearchPrevented ? null
                                : librarySearchSupport.oppositionAgentControllerId(gameData, controllerId)));
        log.info("Game {} - Awaiting {} to choose Ecological Appreciation cards from a pool of {}",
                gameData.id, gameData.playerIdToName.get(controllerId), pool.size());
    }

    private void addMatchingCards(GameData gameData, List<Card> pool, List<Card> cards, int maxManaValue) {
        if (cards == null) {
            return;
        }
        cards.stream()
                .filter(card -> card.hasType(CardType.CREATURE))
                .filter(card -> gameData.manaValueOf(card) <= maxManaValue)
                .forEach(pool::add);
    }
}
