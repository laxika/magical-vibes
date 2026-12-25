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
import com.github.laxika.magicalvibes.service.target.TargetSource;
import com.github.laxika.magicalvibes.service.target.TargetabilityService;
import com.github.laxika.magicalvibes.model.effect.MayEffect;

/**
 * Resolves {@link ExileTargetCreaturesUntilSourceLeavesEffect}: exiles the target creatures and the target creature
 * cards in graveyards together. A target that has since changed zones or can't be targeted any more is skipped
 * (CR 608.2b).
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
    private final TargetabilityService targetabilityService;
    @Autowired @Lazy private EffectHandlerRegistry effectHandlerRegistry;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileTargetCreaturesUntilSourceLeavesEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (ExileTargetCreaturesUntilSourceLeavesEffect) effect;
        List<UUID> targetIds = entry.getTargetIds().isEmpty() && entry.getTargetId() != null
                ? List.of(entry.getTargetId()) : entry.getTargetIds();
        if (targetIds.isEmpty()) {
            return;
        }
        if (e.optionalAtResolution()) {
            MayEffect optionalExile = new MayEffect(new ExileTargetCreaturesUntilSourceLeavesEffect(
                    e.returnToHand(), false), "Exile the chosen creatures or creature cards?");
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
        TargetSource targeting = targetabilityService.of(gameData, entry, null);
        List<Permanent> legalPermanents = new ArrayList<>();
        List<Card> legalGraveyardCards = new ArrayList<>();
        for (UUID targetId : targetIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, targetId);
            if (permanent != null) {
                if (gameQueryService.isCreature(gameData, permanent)
                        && targetabilityService.reason(gameData, permanent, targeting).isEmpty()) {
                    legalPermanents.add(permanent);
                }
                continue;
            }
            Card card = gameQueryService.findCardInGraveyardById(gameData, targetId);
            if (card != null && gameQueryService.canGraveyardCardsBeTargeted(gameData)
                    && entry.isTargetCardSameGraveyardObject(targetId, gameData.graveyardEntryVersion(targetId))) {
                legalGraveyardCards.add(card);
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
