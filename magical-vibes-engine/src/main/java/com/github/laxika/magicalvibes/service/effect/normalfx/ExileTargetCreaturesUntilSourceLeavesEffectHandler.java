package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.DepartureBatch;
import com.github.laxika.magicalvibes.model.Destination;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.action.PendingExileReturn;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetCreaturesUntilSourceLeavesEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import com.github.laxika.magicalvibes.service.effect.EffectHandlerRegistry;
import com.github.laxika.magicalvibes.service.target.TargetLegalityService;
import com.github.laxika.magicalvibes.model.effect.MayEffect;

/**
 * Resolves the mixed-zone exile half of Angel of Serenity. The chosen ids ride on the trigger's
 * {@code targetCardIds} (they were picked from one pool spanning battlefields and graveyards), and the
 * entry records which permanent, or which stay in a graveyard, each one was. A target that has since
 * changed zones or can't be targeted any more is skipped (CR 608.2b).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExileTargetCreaturesUntilSourceLeavesEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final DepartureService departureService;
    private final ExileService exileService;
    @Autowired @Lazy private EffectHandlerRegistry effectHandlerRegistry;
    @Autowired @Lazy private TargetLegalityService targetLegalityService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileTargetCreaturesUntilSourceLeavesEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (ExileTargetCreaturesUntilSourceLeavesEffect) effect;
        List<UUID> chosenCardIds = entry.getTargetCardIds();
        if (chosenCardIds.isEmpty()) {
            return;
        }
        if (e.optionalAtResolution()) {
            MayEffect optionalExile = new MayEffect(new ExileTargetCreaturesUntilSourceLeavesEffect(
                    e.maxTargets(), e.returnToHand(), e.xScaled(), false), "Exile the chosen creatures or creature cards?");
            entry.replaceEffectToResolve(entry.getResolvingEffectIndex(), optionalExile);
            effectHandlerRegistry.getHandler(optionalExile).resolve(gameData, entry, optionalExile);
            return;
        }

        // The source may have left in response to the trigger — then the cards are still exiled,
        // but nothing is left to return them.
        UUID sourcePermanentId = entry.getSourcePermanentId() != null
                && (gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId()) != null
                || gameData.findPhasedOutPermanent(entry.getSourcePermanentId()) != null)
                ? entry.getSourcePermanentId() : null;

        // Every target is judged before any of them leaves (CR 608.2b), and those still legal are exiled together
        // (CR 608.2f): a creature another target animated is one of them.
        List<Permanent> legalPermanents = new ArrayList<>();
        List<Card> legalGraveyardCards = new ArrayList<>();
        for (UUID cardId : chosenCardIds) {
            UUID permanentId = entry.getMixedZoneTargetPermanentIds().get(cardId);
            if (permanentId != null) {
                Permanent target = gameQueryService.findPermanentById(gameData, permanentId);
                if (target != null && gameQueryService.isCreature(gameData, target)
                        && targetLegalityService.checkTriggeredPermanentTargetableReason(
                        gameData, target, entry.getCard(), entry.getControllerId(),
                        entry.getSourcePermanentId()).isEmpty()) {
                    legalPermanents.add(target);
                }
                continue;
            }
            Long graveyardVersion = entry.getMixedZoneTargetGraveyardVersions().get(cardId);
            Card target = gameQueryService.findCardInGraveyardById(gameData, cardId);
            if (graveyardVersion != null && target != null
                    && graveyardVersion == gameData.graveyardEntryVersion(cardId)
                    && gameQueryService.canGraveyardCardsBeTargeted(gameData)) {
                legalGraveyardCards.add(target);
            }
        }

        gameData.beginSimultaneousEventBatch();
        try {
            departureService.departNow(gameData, DepartureBatch.moving(legalPermanents, Destination.exile()),
                    DepartureService.Hooks.afterEach((intent, target, snapshot, leftFor) -> {
                        if (leftFor == Zone.EXILE) {
                            returnWithSource(gameData, entry, e, sourcePermanentId, target, snapshot.ownerId());
                        }
                    }));
            legalGraveyardCards.forEach(target -> exileFromGraveyard(gameData, entry, e, sourcePermanentId, target));
        } finally {
            gameData.endSimultaneousEventBatch();
        }
        permanentRemovalService.removeOrphanedAuras(gameData);
    }

    private void returnWithSource(GameData gameData, StackEntry entry, ExileTargetCreaturesUntilSourceLeavesEffect e,
                                  UUID sourcePermanentId, Permanent permanent, UUID ownerId) {
        gameLogService.append(gameData, GameLog.cardTextCard(permanent.getOriginalCard(), " is exiled by ",
                entry.getCard(), "."));

        // A melded or merged permanent left as several cards, and each of them is returned (CR 713.8c, 731.3c).
        for (Card card : permanent.cardsLeavingBattlefield()) {
            // A token that leaves the battlefield ceases to exist (CR 111.7) — nothing to return.
            if (sourcePermanentId != null && !card.isToken()) {
                registerReturn(gameData, e, sourcePermanentId, card, ownerId);
            }
        }
    }

    private void exileFromGraveyard(GameData gameData, StackEntry entry,
            ExileTargetCreaturesUntilSourceLeavesEffect e, UUID sourcePermanentId, Card card) {
        UUID ownerId = gameQueryService.findGraveyardOwnerById(gameData, card.getId());
        permanentRemovalService.removeCardFromGraveyardByIdForExile(gameData, card.getId());
        exileService.exileCard(gameData, ownerId, card, sourcePermanentId);
        gameLogService.append(gameData, GameLog.cardTextCard(card, " is exiled from a graveyard by ",
                entry.getCard(), "."));

        if (sourcePermanentId != null) {
            registerReturn(gameData, e, sourcePermanentId, card, ownerId);
        }
    }

    private void registerReturn(GameData gameData, ExileTargetCreaturesUntilSourceLeavesEffect e,
            UUID sourcePermanentId, Card card, UUID ownerId) {
        gameData.addExileReturnOnPermanentLeave(sourcePermanentId,
                new PendingExileReturn(card, ownerId, false, e.returnToHand()).throughLeavesAbility(true));
        log.info("Game {} - {} exiled until its exiler leaves the battlefield", gameData.id, card.getName());
    }
}
