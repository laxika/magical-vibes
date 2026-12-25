package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExileAccessScope;
import com.github.laxika.magicalvibes.model.ExilePlayCostModifier;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Shared exile helpers used by every "normal" Exile effect handler.
 *
 * <p>Extracted verbatim from {@code ExileResolutionService}; behavior is identical.
 */
@Slf4j
@Component
public class ExileSupport {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final PlayerInputService playerInputService;

    public ExileSupport(GameQueryService gameQueryService,
                        PredicateEvaluationService predicateEvaluationService,
                        GameLogService gameLogService,
                        PermanentRemovalService permanentRemovalService,
                        PlayerInputService playerInputService) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.gameLogService = gameLogService;
        this.permanentRemovalService = permanentRemovalService;
        this.playerInputService = playerInputService;
    }

    /**
     * Exiles {@code permanent} outright (no return), logs it against {@code sourceCardName}, and
     * cleans up any orphaned Auras. Shared by the edict-style exile paths (Doomfall).
     */
    public void exilePermanentAndLog(GameData gameData, Permanent permanent, String sourceCardName) {
        Card card = permanent.getCard();
        permanentRemovalService.removePermanentToExile(gameData, permanent);
        gameLogService.append(gameData, GameLog.cardThen(card, " is exiled."));
        log.info("Game {} - {} exiles {}", gameData.id, sourceCardName, card.getName());
        permanentRemovalService.removeOrphanedAuras(gameData);
    }

    /** Exiles a permanent and keeps the card associated with the source permanent. */
    public boolean exilePermanentAndTrackWithSource(GameData gameData, Permanent permanent,
                                                    UUID sourcePermanentId, Card sourceCard) {
        return exilePermanentAndTrackWithSource(gameData, permanent, sourcePermanentId, sourceCard, null);
    }

    /** Associates the exile with one linked ability of the source permanent. */
    public boolean exilePermanentAndTrackWithSource(GameData gameData, Permanent permanent,
                                                    UUID sourcePermanentId, Card sourceCard, String abilityLink) {
        List<Card> exiledCards = permanent.cardsLeavingBattlefield();
        UUID fallbackOwnerId = gameData.findControllerOf(permanent);
        if (!permanentRemovalService.removePermanentToExile(gameData, permanent)) {
            return false;
        }

        for (Card exiledCard : exiledCards) {
            if (exiledCard.isToken()) {
                gameData.removeFromExile(exiledCard.getId());
                continue;
            }

            var exiledEntry = gameData.findExiledCard(exiledCard.getId());
            UUID ownerId = exiledEntry != null ? exiledEntry.ownerId() : fallbackOwnerId;
            gameData.removeFromExile(exiledCard.getId());
            gameData.addToExile(ownerId, exiledCard, sourcePermanentId);
            if (abilityLink != null) {
                synchronized (gameData.exiledCards) {
                    gameData.exiledCards.replaceAll(exiled -> exiled.card().getId().equals(exiledCard.getId())
                            ? exiled.withAbilityLink(abilityLink) : exiled);
                }
            }

            grantPersistentCastPermission(gameData, exiledCard, sourceCard, sourcePermanentId);

            gameLogService.append(gameData, GameLog.cardTextCard(exiledCard, " is exiled by ", sourceCard, "."));
            log.info("Game {} - {} exiles {} (tracked with source)",
                    gameData.id, sourceCard.getName(), exiledCard.getName());
        }
        permanentRemovalService.removeOrphanedAuras(gameData);
        return true;
    }

    /**
     * Gives a card just exiled with {@code sourceCard}'s ability the play permission of the source's
     * static "you may play cards exiled with this" effect when that permission outlives the source
     * (Tibalt, Cosmic Impostor's emblem).
     */
    void grantPersistentCastPermission(GameData gameData, Card exiledCard, Card sourceCard,
                                       UUID sourcePermanentId) {
        UUID sourceControllerId = gameQueryService.findPermanentController(gameData, sourcePermanentId);
        if (sourceControllerId == null) {
            return;
        }
        for (CardEffect staticEffect : sourceCard.getStaticEffects()) {
            if (!(staticEffect instanceof AllowCastFromCardsExiledWithSourceEffect permission)
                    || !permission.persistsAfterSourceLeaves()) {
                continue;
            }
            if (permission.ownOnly() && !sourceControllerId.equals(exiledCard.getOwnerId())) {
                continue;
            }
            if (!CastingPermissionService.permissionReaches(predicateEvaluationService, gameData,
                            exiledCard, permission)) {
                continue;
            }
            UUID permittedPlayer = permission.accessScope() == ExileAccessScope.EXILER
                    ? gameData.findExiledCard(exiledCard.getId()).ownerId() : sourceControllerId;
            ExilePlayPermissionEffect granted = CastingPermissionService.playableAs(exiledCard,
                    new ExilePlayPermissionEffect(permittedPlayer)
                            .withManaSpending(permission.manaSpending())
                            .withWithoutPayingManaCost(permission.withoutPayingManaCost()), permission);
            gameData.grantExilePlayPermission(exiledCard.getId(), granted, null, permittedPlayer,
                    Duration.PERMANENT);
            return;
        }
    }

    /**
     * Grants {@code ownerId} permission to play (cast) the exiled card until the end of their next turn.
     *
     * <p>The permission waits for the owner's next actual turn, including extra turns, and ends at that turn's
     * cleanup step (CR 514.2).
     */
    public void grantPlayUntilOwnersNextTurn(GameData gameData, UUID cardId, UUID ownerId) {
        gameData.grantExilePlayPermission(cardId, ownerId, Duration.UNTIL_END_OF_YOUR_NEXT_TURN);
    }

    /**
     * Grants {@code ownerId} permission to play the exiled card only during their next turn ("during your next
     * turn" wording), so the permission is unusable on the current turn and the turns between.
     */
    public void grantPlayDuringOwnersNextTurn(GameData gameData, UUID cardId, UUID ownerId) {
        gameData.grantExilePlayPermission(cardId, ownerId, Duration.DURING_YOUR_NEXT_TURN);
    }

    /** Grants an owner permission to play a card from exile for as long as it remains exiled. */
    public void grantPlayWhileExiled(GameData gameData, UUID cardId, UUID ownerId) {
        gameData.grantExilePlayPermission(cardId, ownerId, Duration.PERMANENT);
    }

    /** Grants an owner permission to cast, not play, a card from exile for a fixed generic alternative cost. */
    public void grantCastWhileExiledForGenericCost(GameData gameData, Card card, UUID ownerId, int genericCost) {
        grantPlayWhileExiled(gameData, card.getId(), ownerId);
        gameData.updateExilePlayPermission(card.getId(), granted -> CastingPermissionService.castOnly(card, granted)
                .withWithoutPayingManaCost(true)
                .withCostModifier(new ExilePlayCostModifier(ownerId, null, genericCost)));
    }

    /**
     * Grants an owner permission to play a card from exile and records a cost increase for players
     * who are opponents of {@code sourceControllerId}.
     */
    public void grantPlayWhileExiledWithOpponentTax(GameData gameData, UUID cardId, UUID ownerId,
                                                     UUID sourceControllerId, int amount) {
        grantPlayWhileExiled(gameData, cardId, ownerId);
        gameData.updateExilePlayPermission(cardId, granted -> granted.withCostModifier(
                new ExilePlayCostModifier(ownerId, sourceControllerId, amount)));
    }

    /**
     * Grants permission until the next end step belonging to {@code ownerId}. If that player's
     * current end step has already begun, the permission lasts through their following turn.
     */
    public void grantPlayUntilOwnersNextEndStep(GameData gameData, UUID cardId, UUID ownerId) {
        gameData.grantExilePlayPermission(cardId, ownerId, Duration.UNTIL_YOUR_NEXT_END_STEP);
    }
}
