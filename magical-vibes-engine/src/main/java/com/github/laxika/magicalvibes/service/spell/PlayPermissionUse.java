package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.service.OutsideGameCards;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** Takes a card played or cast from exile or from outside the game from there, using up the permission that let it be. */
@Component
@RequiredArgsConstructor
public class PlayPermissionUse {

    private final CastingPermissionService castingPermissionService;

    /** Takes the card {@code cardId} out of {@code ownerId}'s cards outside the game and uses up its permission. */
    public void leaveOutsideGame(GameData gameData, UUID ownerId, UUID cardId) {
        List<Card> sideboard = OutsideGameCards.view(gameData, ownerId);
        boolean removed = sideboard != null && sideboard.removeIf(card -> card.getId().equals(cardId));
        if (!removed) {
            throw new IllegalStateException("Outside-game play permission is no longer available");
        }
        gameData.spendPlayFromOutsideGame(cardId);
    }

    /**
     * Commits a successful cast, or a land play, of {@code face} by moving the card out of exile and consuming the
     * permissions that let it be played as that face.
     */
    public void leaveExile(GameData gameData, UUID playerId, UUID exileCardId, boolean sourceFreeCast,
                           boolean collectionCounterPermission, boolean copy, boolean directExilePlayPermission,
                           Card face) {
        if (directExilePlayPermission && !copy
                && !gameData.hasExilePlayPermissionRemaining(exileCardId)) {
            throw new IllegalStateException("Exile play limit has been reached");
        }
        if (collectionCounterPermission
                && !castingPermissionService.consumeCollectionCounterPermission(
                        gameData, playerId, exileCardId, face)) {
            throw new IllegalStateException("Collection-counter exile cast permission is no longer available");
        }
        if (sourceFreeCast
                && !castingPermissionService.consumeFreeCastFromExiledWithSource(
                        gameData, playerId, exileCardId, face)) {
            throw new IllegalStateException("Exile cast permission is no longer available");
        }
        if (!sourceFreeCast && !copy) {
            castingPermissionService.markOncePerTurnExileCastPermissionUsed(gameData, playerId, exileCardId, face);
            castingPermissionService.consumeTemporaryCastFromExiledWithSource(gameData, playerId, exileCardId, face);
        }
        if (directExilePlayPermission && !copy
                && !gameData.consumeExileSpellTypePermission(exileCardId, face)) {
            throw new IllegalStateException("A spell of this card type has already been cast with this permission");
        }
        if (directExilePlayPermission && !copy
                && !gameData.consumeExilePlayPermission(exileCardId)) {
            throw new IllegalStateException("Exile play limit has been reached");
        }
        gameData.removeFromExile(exileCardId);
    }
}
