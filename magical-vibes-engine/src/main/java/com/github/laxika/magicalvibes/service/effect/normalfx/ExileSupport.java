package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.SplitCardCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExileAccessScope;
import com.github.laxika.magicalvibes.model.ExilePlayCostModifier;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingKnowledgePoolCast;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.cast.CastingPermissionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/**
 * Shared exile helpers used by every "normal" Exile effect handler and by input dispatch
 * (Knowledge Pool cast choice).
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
    private final InputCompletionService inputCompletionService;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private SplitCardCastSupport splitCardCastSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private ExileFreeCastSupport exileFreeCastSupport;
    @org.springframework.beans.factory.annotation.Autowired
    @Lazy
    private CastingPermissionService castingPermissionService;

    // @Lazy mirrors ExileFreeCastSupport: breaks the cycle back through the input services.
    public ExileSupport(GameQueryService gameQueryService,
                        PredicateEvaluationService predicateEvaluationService,
                        GameLogService gameLogService,
                        PermanentRemovalService permanentRemovalService,
                        PlayerInputService playerInputService,
                        @Lazy InputCompletionService inputCompletionService) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.gameLogService = gameLogService;
        this.permanentRemovalService = permanentRemovalService;
        this.playerInputService = playerInputService;
        this.inputCompletionService = inputCompletionService;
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
            if (permission.filter() != null
                    && !predicateEvaluationService.matchesCardPredicate(exiledCard, permission.filter(), null, gameData)) {
                continue;
            }
            UUID permittedPlayer = permission.accessScope() == ExileAccessScope.EXILER
                    ? gameData.findExiledCard(exiledCard.getId()).ownerId() : sourceControllerId;
            ExilePlayPermissionEffect granted = new ExilePlayPermissionEffect(permittedPlayer)
                    .withManaSpending(permission.manaSpending())
                    .withWithoutPayingManaCost(permission.withoutPayingManaCost());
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

    /** Grants an owner permission to cast a card from exile for a fixed generic alternative cost. */
    public void grantCastWhileExiledForGenericCost(GameData gameData, UUID cardId, UUID ownerId,
                                                   int genericCost) {
        grantPlayWhileExiled(gameData, cardId, ownerId);
        gameData.updateExilePlayPermission(cardId, granted -> granted.withWithoutPayingManaCost(true)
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

    /**
     * Handles the player's Knowledge Pool cast choice.
     * Called from GameService.handleMultipleCardsChosen dispatch.
     *
     * <p>The choice was begun while the Knowledge Pool trigger was resolving, so every path out of
     * here must end through the shared {@link InputCompletionService} epilogue: it resumes the stack
     * entry parked in {@code GameData.pendingEffectResolutionEntry}. Ending any other way leaves that
     * entry dangling, which wedges {@code GameData.deferPlayerLossCheck} so no player can ever lose
     * to a state-based action again. The exceptions are the choices a cast pauses for (a face, a half, a
     * target), whose answers end the cast through that epilogue in turn.
     */
    public void handleKnowledgePoolCastChoice(GameData gameData, Player player, List<UUID> cardIds) {
        UUID playerId = player.getId();
        PendingKnowledgePoolCast pendingCast = gameData.pollPendingInteraction(PendingKnowledgePoolCast.class);
        UUID kpPermanentId = pendingCast != null ? pendingCast.sourcePermanentId() : null;

        // Clear interaction state
        gameData.interaction.clearAwaitingInput();

        if (cardIds == null || cardIds.isEmpty()) {
            // Player declined
            String playerName = gameData.playerIdToName.get(playerId);
            String logEntry = playerName + " declines to cast a spell from Knowledge Pool.";
            gameLogService.append(gameData, GameLog.text(logEntry));
            log.info("Game {} - {} declines Knowledge Pool cast", gameData.id, playerName);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        UUID chosenCardId = cardIds.getFirst();

        // Find the chosen card in the KP pool
        // Rechecks the answer against the pool; the offer was read under the pool's copy effect.
        List<Card> pool = gameData.getCardsExiledByPermanent(kpPermanentId);
        if (pool.isEmpty()) {
            log.warn("Game {} - Knowledge Pool pool not found for permanent {}", gameData.id, kpPermanentId);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        Card chosenCard = null;
        for (Card c : pool) {
            if (c.getId().equals(chosenCardId)) {
                chosenCard = c;
                break;
            }
        }

        if (chosenCard == null) {
            log.warn("Game {} - Chosen card {} not found in Knowledge Pool", gameData.id, chosenCardId);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        if (!SplitCardCastSupport.isSplitCard(chosenCard)) {
            // Cast as any other free cast from exile: the caster picks a modal double-faced card's face or an adventurer
            // card's Adventure, and only the face cast is judged (CR 712.8b, 712.8c, 716.3, 716.3a). A card that can't
            // be cast stays exiled with Knowledge Pool; the cast ends through the input epilogue.
            exileFreeCastSupport.castFromExileWithoutPaying(gameData, player, chosenCard.getId());
            return;
        }
        if (chosenCard.isCastOnlyFromGraveyard()) {
            gameLogService.append(gameData, GameLog.cardThen(chosenCard,
                    " cannot be cast from exile and stays exiled."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        // CR 608.2g, CR 601.3: a "can't cast" that applies (Rule of Law after the spell that triggered this), or the
        // card's own "cast only during combat" (only its type's timing is ignored: Knowledge Pool's ruling), stops the
        // cast; nothing moves the card, so it stays exiled with Knowledge Pool.
        if (!castingPermissionService.mayBeginCastDuringResolution(gameData, playerId, chosenCard)
                || !castingPermissionService.canCastWithSpellTimingRestriction(gameData, playerId, chosenCard)
                || !castingPermissionService.canCastWithCastCondition(gameData, playerId, chosenCard)) {
            gameLogService.append(gameData, GameLog.cardThen(chosenCard,
                    " can't be cast right now (Knowledge Pool) and stays exiled."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (chosenCard.getCastingCosts().stream().anyMatch(e -> e instanceof SacrificePermanentCost sacrifice
                && sacrifice.sacrificesChosenCreature())) {
            gameLogService.append(gameData, GameLog.cardThen(chosenCard,
                    " has a mandatory additional cost that can't be paid (Knowledge Pool) and stays exiled."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }
        if (!splitCardCastSupport.beginFromExile(gameData, playerId, chosenCard, false,
                SplitCardCast.ExileCast.ofCard(), Integer.MAX_VALUE, null, null)) {
            gameLogService.append(gameData, GameLog.cardThen(chosenCard,
                    " has no half that can be cast (Knowledge Pool) and stays exiled."));
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
        }
    }
}
