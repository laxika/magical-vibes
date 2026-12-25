package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.SelectionCount;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.DoomsdayEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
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
public class DoomsdayEffectHandler implements ChosenCardsEffectHandlerBean {

    private static final int KEPT_CARDS = 5;

    private final GameLogService gameLogService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final LibrarySearchSupport librarySearchSupport;
    private final OppositionAgentSupport oppositionAgentSupport;
    private final PutOnLibraryTopSupport putOnLibraryTopSupport;
    private final GraveyardService graveyardService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return DoomsdayEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        String controllerName = gameData.playerIdToName.get(controllerId);
        String cardName = entry.getCard().getName();

        // "Search your library and graveyard": the library search is begun, and recorded, whatever is chosen (CR
        // 701.23a). Doomsday has no shuffle, so a prevented one shuffles nothing and the graveyard is still searched.
        // Under an opponent's Aven Mindcensor only the library's top cards can be found; the others are still among
        // "the rest" that is exiled (CR 701.23f).
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, false);
        List<Card> pool = new ArrayList<>(begun == null ? List.of() : begun.searchableCards(gameData));
        pool.addAll(gameData.playerGraveyards.getOrDefault(controllerId, List.of()));

        if (pool.isEmpty()) {
            exileEverything(gameData, controllerId);
            gameLogService.append(gameData, GameLog.text(controllerName + " has no cards in their library or graveyard (" + cardName + ")."));
            return;
        }

        // Cards searched for without a quality have to be found, as many as there are (CR 701.23d).
        int count = Math.min(KEPT_CARDS, pool.size());
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.CardPick(
                oppositionAgentSupport.finderOf(gameData, begun, controllerId), pool, SelectionCount.exactly(count),
                GameText.plain("Choose " + (count == 1 ? "a card" : count + " cards") + " from your library and "
                        + "graveyard to put on top of your library. The rest are exiled."),
                new CardChoiceContext.ForEffect(effect)));
        log.info("Game {} - Awaiting {} to choose {} cards for {} (pool of {})",
                gameData.id, controllerName, count, cardName, pool.size());
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        UUID controllerId = entry.getControllerId();
        if (oppositionAgentSupport.exilesFound(gameData, controllerId, player.getId(), cards)) {
            exileEverything(gameData, controllerId);
            return Epilogue.FINISH;
        }
        List<Card> graveyard = gameData.playerGraveyards.get(controllerId);
        List<Card> keptFromGraveyard = cards.stream().filter(graveyard::contains).toList();
        gameData.playerDecks.get(controllerId).removeAll(cards);
        graveyard.removeAll(keptFromGraveyard);
        exileEverything(gameData, controllerId);
        graveyardService.notifyCardsLeftGraveyard(gameData, controllerId, keptFromGraveyard);
        return putOnLibraryTopSupport.putOnTop(gameData, controllerId, cards, false);
    }

    /** Exiles all that is left in the player's library and graveyard, together. */
    private void exileEverything(GameData gameData, UUID playerId) {
        List<Card> library = gameData.playerDecks.get(playerId);
        List<Card> graveyard = gameData.playerGraveyards.get(playerId);
        List<Card> fromGraveyard = List.copyOf(graveyard);
        List<Card> exiled = new ArrayList<>(library);
        exiled.addAll(fromGraveyard);
        if (exiled.isEmpty()) {
            return;
        }
        library.clear();
        graveyard.clear();
        graveyardService.notifyCardsExiledFromGraveyard(gameData, playerId, fromGraveyard);
        gameData.runAsSingleCardExileBatch(() -> exiled.forEach(card -> gameData.addToExile(playerId, card)));
        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(playerId) + " exiles " + exiled.size()
                + " card" + (exiled.size() != 1 ? "s" : "") + " (Doomsday)."));
    }
}
