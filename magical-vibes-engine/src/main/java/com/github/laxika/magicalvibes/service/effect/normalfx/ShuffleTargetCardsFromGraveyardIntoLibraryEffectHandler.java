package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleTargetCardsFromGraveyardIntoLibraryEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves {@link ShuffleTargetCardsFromGraveyardIntoLibraryEffect}: the target cards still in the graveyard's owner's
 * graveyard as the objects they were targeted as are put into that player's library, which is then shuffled. Cards
 * that became illegal targets stay where they are (CR 608.2b), including every card once graveyard cards can't be
 * targeted (Ground Seal).
 *
 * <p>A target player's graveyard: the target player shuffles, even with no card chosen or every card illegal; a
 * player who is no longer a legal target was dropped from the entry, so nothing happens (Memory's Journey's and
 * Loaming Shaman's rulings). The controller's graveyard: the controller's library is shuffled when a card moved or
 * when {@code shufflesWithoutTargets} says so; {@code optional} first offers the "you may" on resolution.
 */
@Component
@RequiredArgsConstructor
public class ShuffleTargetCardsFromGraveyardIntoLibraryEffectHandler implements NormalEffectHandlerBean {

    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final GraveyardReturnSupport graveyardReturnSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ShuffleTargetCardsFromGraveyardIntoLibraryEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var shuffle = (ShuffleTargetCardsFromGraveyardIntoLibraryEffect) effect;
        if (shuffle.targetPlayer()) {
            resolveForTargetPlayer(gameData, entry, effect);
            return;
        }
        if (shuffle.optional()) {
            if (shuffle.skipsWithoutTargets()
                    && (entry.getTargetCardIds() == null || entry.getTargetCardIds().isEmpty())) {
                return;
            }
            // The "you may" is decided on resolution; the chosen targets stay on the entry
            int effectIndex = entry.getEffectsToResolve().indexOf(effect);
            entry.insertEffectsToResolve(effectIndex + 1, List.of(new MayEffect(
                    ShuffleTargetCardsFromGraveyardIntoLibraryEffect.fromYourGraveyardAlwaysShuffling(
                            shuffle.filter(), shuffle.maxTargets()),
                    "Shuffle the target cards from your graveyard into your library?")));
            return;
        }
        UUID controllerId = entry.getControllerId();
        List<UUID> targetCardIds = legalTargetCardIds(gameData, entry.getTargetCardIds());
        if (targetCardIds.isEmpty()) {
            if (shuffle.shufflesWithoutTargets()) {
                LibraryShuffleHelper.shuffleLibrary(gameData, controllerId);
            }
            return;
        }
        moveIntoLibrary(gameData, entry, targetCardIds, controllerId);
        LibraryShuffleHelper.shuffleLibrary(gameData, controllerId);
    }

    private void resolveForTargetPlayer(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID targetPlayerId = entry.getTargetId();
        if (targetPlayerId == null || !gameData.playerIds.contains(targetPlayerId)) {
            targetPlayerId = entry.targetsForEffect(effect).stream()
                    .filter(gameData.playerIds::contains)
                    .findFirst()
                    .orElse(null);
        }
        if (targetPlayerId == null) {
            return;
        }
        List<UUID> graveyardIds = gameData.playerGraveyards.getOrDefault(targetPlayerId, List.of()).stream()
                .map(card -> card.getId())
                .toList();
        List<UUID> targetCardIds = legalTargetCardIds(gameData, entry.getTargetCardIdsForEffect(effect)).stream()
                .filter(graveyardIds::contains)
                .toList();
        int moved = targetCardIds.isEmpty() ? 0 : moveIntoLibrary(gameData, entry, targetCardIds, targetPlayerId);
        LibraryShuffleHelper.shuffleLibrary(gameData, targetPlayerId);
        if (moved == 0) {
            gameLogService.append(gameData, GameLog.textCardText(
                    gameData.playerIdToName.get(targetPlayerId) + " shuffles their library (", entry.getCard(), ")."));
        }
    }

    private List<UUID> legalTargetCardIds(GameData gameData, List<UUID> targetCardIds) {
        if (targetCardIds == null || !gameQueryService.canGraveyardCardsBeTargeted(gameData)) {
            return List.of();
        }
        return targetCardIds;
    }

    private int moveIntoLibrary(GameData gameData, StackEntry entry, List<UUID> targetCardIds, UUID ownerId) {
        var library = gameData.playerDecks.get(ownerId);
        return graveyardReturnSupport.processTargetedGraveyardTargets(gameData, entry, targetCardIds, ownerId,
                (graveyard, card) -> library.add(card),
                " shuffles ", " from graveyard into their library.");
    }
}
