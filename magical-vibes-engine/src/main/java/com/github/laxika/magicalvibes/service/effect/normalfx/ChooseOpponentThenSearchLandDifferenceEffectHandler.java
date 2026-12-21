package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.LibrarySearchFollowUp;
import com.github.laxika.magicalvibes.model.LibrarySearchParams;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOpponentThenSearchLandDifferenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Resolves Boreas Charger's resolution-time opponent choice and land search. The library is searched and shuffled on
 * every path, also when no opponent controls more lands (its ruling) or the chosen one no longer does: the search is
 * recorded whatever it finds, and a prevented search still shuffles.
 */
@Component
@RequiredArgsConstructor
public class ChooseOpponentThenSearchLandDifferenceEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final LibrarySearchSupport librarySearchSupport;
    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseOpponentThenSearchLandDifferenceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var searchEffect = (ChooseOpponentThenSearchLandDifferenceEffect) effect;
        UUID controllerId = entry.getControllerId();
        List<UUID> eligibleOpponents = eligibleOpponents(gameData, controllerId);
        if (eligibleOpponents.isEmpty()) {
            // Its ruling: with no opponent controlling more lands you still search (finding no Plains) and shuffle.
            LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, true);
            if (begun != null) {
                librarySearchSupport.endSearch(gameData, begun, true, gameData.playerIdToName.get(controllerId)
                        + " searches their library but no opponent controls more lands. Library is shuffled.");
            }
            return;
        }

        if (eligibleOpponents.size() == 1) {
            beginSearch(gameData, controllerId, eligibleOpponents.getFirst(), searchEffect.subtype(),
                    entry.getCard().getName());
            return;
        }

        gameData.interaction.setPermanentChoiceContext(
                new PermanentChoiceContext.ChooseOpponentThenSearchLandDifference(
                        controllerId, searchEffect.subtype(), entry.getCard().getName()));
        playerInputService.beginPlayerChoice(gameData, controllerId, eligibleOpponents,
                entry.getCard().getName() + " — choose an opponent who controls more lands than you.");
    }

    /**
     * Refuses {@code chosenOpponentId} unless a resolution is parked for the choice and the opponent still controls
     * more lands than the controller. Changes nothing, so a refused answer leaves the prompt waiting.
     */
    public void checkChoice(GameData gameData, UUID chosenOpponentId,
                            PermanentChoiceContext.ChooseOpponentThenSearchLandDifference context) {
        if (gameData.pendingEffectResolutionEntry == null
                || !eligibleOpponents(gameData, context.controllerId()).contains(chosenOpponentId)) {
            throw new IllegalStateException("Invalid opponent choice");
        }
    }

    /** The controller's answer, already checked with {@link #checkChoice}: the search for the land difference. */
    public void completeChoice(GameData gameData, UUID chosenOpponentId,
                               PermanentChoiceContext.ChooseOpponentThenSearchLandDifference context) {
        beginSearch(gameData, context.controllerId(), chosenOpponentId, context.subtype(),
                context.sourceCardName());
    }

    private void beginSearch(GameData gameData, UUID controllerId, UUID opponentId,
                             CardSubtype subtype, String sourceCardName) {
        LibrarySearchSupport.BegunSearch begun = librarySearchSupport.beginSearch(gameData, controllerId, true);
        if (begun == null) {
            return;
        }

        String playerName = gameData.playerIdToName.get(controllerId);
        int difference = countLands(gameData, opponentId) - countLands(gameData, controllerId);
        if (difference <= 0) {
            librarySearchSupport.endSearch(gameData, begun, true, playerName + " searches their library for no "
                    + subtype.getDisplayName() + " cards. Library is shuffled.");
            return;
        }

        List<Card> deck = gameData.playerDecks.get(controllerId);
        if (deck == null || deck.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, true,
                    playerName + " searches their library but it is empty. Library is shuffled.");
            return;
        }

        List<Card> matchingCards = begun.searchableCards(gameData).stream()
                .filter(card -> card.getSubtypes().contains(subtype))
                .toList();
        if (matchingCards.isEmpty()) {
            librarySearchSupport.endSearch(gameData, begun, true, playerName + " searches their library but finds no "
                    + subtype.getDisplayName() + " cards. Library is shuffled.");
            return;
        }

        LibrarySearchFollowUp followUp = difference > 1
                ? LibrarySearchFollowUp.forLandSubtypeToHand(difference - 1, subtype)
                : LibrarySearchFollowUp.NONE;
        librarySearchSupport.sendLibrarySearchToPlayer(gameData, begun,
                LibrarySearchParams.builder(controllerId, new ArrayList<>(matchingCards))
                        .reveals(true)
                        .canFailToFind(true)
                        .destination(LibrarySearchDestination.BATTLEFIELD_TAPPED)
                        .shuffleAfterSelection(difference == 1)
                        .followUp(followUp)
                        .filterPredicate(new CardSubtypePredicate(subtype))
                        .build(),
                sourceCardName + " — search your library for a " + subtype.getDisplayName()
                        + " card to put onto the battlefield tapped.",
                true);
    }

    private List<UUID> eligibleOpponents(GameData gameData, UUID controllerId) {
        return gameData.orderedPlayerIds.stream()
                .filter(playerId -> !playerId.equals(controllerId))
                .filter(playerId -> gameQueryService.controlsMoreLandsThan(gameData, playerId, controllerId))
                .toList();
    }

    private int countLands(GameData gameData, UUID playerId) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return 0;
        }
        return (int) battlefield.stream()
                .filter(permanent -> gameQueryService.isLand(gameData, permanent))
                .count();
    }
}
