package com.github.laxika.magicalvibes.service.exile;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExilePlayGrantBySource;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExilePlayPermissionEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Puts cards into exile, tracked with the permanent that exiled them when there is one. A card exiled with a source
 * that has a this-turn "you may play cards exiled with this" grant ({@link ExilePlayGrantBySource}) gets that
 * permission as it arrives, when the grant covers it (CR 611.2c).
 */
@Service
public class ExileService {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;

    @Autowired
    public ExileService(GameQueryService gameQueryService, PredicateEvaluationService predicateEvaluationService) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
    }

    public ExileService(GameQueryService gameQueryService) {
        this(gameQueryService, null);
    }

    /**
     * Exiles a card, adding it to the specified player's exile zone.
     */
    public void exileCard(GameData gameData, UUID ownerId, Card card) {
        gameData.addToExile(ownerId, card);
    }

    /**
     * Exiles a card and tracks it with a source permanent (imprint).
     */
    public void exileCard(GameData gameData, UUID ownerId, Card card, UUID sourcePermanentId) {
        gameData.addToExile(ownerId, card, sourcePermanentId);
        grantSourcePlayPermission(gameData, card, sourcePermanentId);
    }

    /**
     * Exiles a card tracked with {@code entering}, a permanent still entering the battlefield whose "as this enters"
     * replacement exiles it (CR 614.1c), as exiled by the copy effect supplying its abilities, so its linked readers
     * read it once it is on the battlefield (CR 607.1, 707.7).
     */
    public void exileCardWithEntering(GameData gameData, UUID ownerId, Card card, Permanent entering) {
        gameData.addToExileUnderScope(ownerId, card, entering.getId(), entering.getCard().getCopyScopeId());
        grantSourcePlayPermission(gameData, card, entering.getId());
    }

    /** Exiles a card face up, tracked with a source permanent, while remembering which player exiled it. */
    public void exileCard(GameData gameData, UUID ownerId, Card card, UUID sourcePermanentId, UUID exilerId) {
        gameData.addToExile(ownerId, card, sourcePermanentId, false, exilerId);
        grantSourcePlayPermission(gameData, card, sourcePermanentId);
    }

    /**
     * Exiles a card face down (CR 406.3), optionally tracked with a source permanent.
     */
    public void exileCardFaceDown(GameData gameData, UUID ownerId, Card card, UUID sourcePermanentId) {
        gameData.addToExile(ownerId, card, sourcePermanentId, true);
        recordWhetherAnyoneMayLook(gameData, card, sourcePermanentId);
        grantSourcePlayPermission(gameData, card, sourcePermanentId);
    }

    /** Exiles a card face down while remembering which player exiled it. */
    public void exileCardFaceDown(GameData gameData, UUID ownerId, Card card, UUID sourcePermanentId,
                                  UUID exilerId) {
        gameData.addToExile(ownerId, card, sourcePermanentId, true, exilerId);
        recordWhetherAnyoneMayLook(gameData, card, sourcePermanentId);
        grantSourcePlayPermission(gameData, card, sourcePermanentId);
    }

    /**
     * Records an exiled card as the imprint of the permanent that exiled it. No-op if the
     * source permanent has already left the battlefield.
     */
    public void setImprintedCardOnPermanent(GameData gameData, UUID sourcePermanentId, Card card) {
        Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
        if (source != null) {
            gameData.setImprintedCard(source.getCard(), card);
        }
        gameData.associateExiledCardWithSource(card.getId(), sourcePermanentId);
        recordWhetherAnyoneMayLook(gameData, card, sourcePermanentId);
    }

    /**
     * Records on a card just exiled face down with {@code sourcePermanentId} whether the exiling ability lets nobody
     * look at it (CR 406.3): read from the resolving ability's card when that ability is the source's, which keeps the
     * abilities its source had (CR 113.7a), else from the source as it is now (a replacement).
     */
    private void recordWhetherAnyoneMayLook(GameData gameData, Card card, UUID sourcePermanentId) {
        if (sourcePermanentId == null || !gameData.isExiledFaceDown(card.getId())) {
            return;
        }
        StackEntry resolving = gameData.resolvingEntry != null
                ? gameData.resolvingEntry : gameData.pendingEffectResolutionEntry;
        Card source = null;
        if (resolving != null && sourcePermanentId.equals(resolving.getSourcePermanentId())) {
            source = resolving.getCard();
        } else {
            Permanent permanent = gameQueryService.findPermanentById(gameData, sourcePermanentId);
            if (permanent != null) {
                source = permanent.getCard();
            }
        }
        if (source != null && FaceDownVisibility.exilesWithoutLook(source)) {
            gameData.recordExiledWithoutLook(card.getId());
        }
    }

    /**
     * Gives the card just exiled with {@code sourcePermanentId} the source's this-turn play grant when the grant covers
     * it: the cards a grant over the cards exiled with the source names include the ones exiled with it after it began
     * (CR 611.2c), those exiled by an ability of the granting ability's copy effect (CR 607.1, 707.7). A card a
     * replacement kept out of exile, or a source no longer on the battlefield, gets nothing.
     */
    private void grantSourcePlayPermission(GameData gameData, Card card, UUID sourcePermanentId) {
        ExilePlayGrantBySource grant = sourcePermanentId == null ? null
                : gameData.exilePlayGrantBySource(sourcePermanentId);
        if (grant == null) {
            return;
        }
        ExiledCardEntry exiled = gameData.findExiledCard(card.getId());
        Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
        ExilePlayPermissionEffect permission = grant.permission();
        if (exiled == null || source == null || !SubjectResolutionService.namesExiledCard(source,
                grant.copyScopeId(), permission.holderId(), exiled, grant.cards(), (judged, ownerId, filter) ->
                        predicateEvaluationService != null && predicateEvaluationService.matchesCardPredicate(
                                judged, filter, source.getCard().getId(), gameData, ownerId))) {
            return;
        }
        gameData.grantExilePlayPermission(card.getId(),
                card.hasType(CardType.LAND) ? permission.withCostModifier(null) : permission,
                null, permission.holderId(), Duration.UNTIL_END_OF_TURN);
    }
}
