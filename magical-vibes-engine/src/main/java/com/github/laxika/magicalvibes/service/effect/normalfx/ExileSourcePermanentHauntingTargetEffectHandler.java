package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.action.PendingExileReturn;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSourcePermanentHauntingTargetEffect;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** Exiles the source card and links it to the targeted creature until that creature leaves the battlefield. */
@Component
@RequiredArgsConstructor
public class ExileSourcePermanentHauntingTargetEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final PermanentRemovalService permanentRemovalService;
    private final ExileService exileService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExileSourcePermanentHauntingTargetEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID sourcePermanentId = entry.getSourcePermanentId();
        if (sourcePermanentId == null) {
            return;
        }

        Permanent source = gameQueryService.findPermanentById(gameData, sourcePermanentId);
        UUID targetId = targetId(entry, effect);
        Permanent target = targetId == null ? null : gameQueryService.findPermanentById(gameData, targetId);
        if (target == null) {
            return;
        }

        if (source != null) {
            // Every card a melded or merged source was haunts the creature (CR 713.8c, 731.3c).
            List<Card> leavingCards = source.cardsLeavingBattlefield();
            UUID controllerId = gameQueryService.findPermanentController(gameData, sourcePermanentId);
            if (!permanentRemovalService.removePermanentToExile(gameData, source)) {
                return;
            }
            for (Card card : leavingCards) {
                if (gameData.findExiledCard(card.getId()) != null) {
                    haunt(gameData, card, card.getOwnerId() != null ? card.getOwnerId() : controllerId, target);
                }
            }
            return;
        }
        // An activated ability exiles its source only from the battlefield (Kaya, Ghost Haunter);
        // the graveyard path is the haunt trigger, which exiles the dying card itself.
        if (entry.getEntryType() == StackEntryType.ACTIVATED_ABILITY) {
            return;
        }
        Card sourceCard = entry.getSourceObjectCard();
        UUID graveyardOwnerId = gameQueryService.findGraveyardOwnerById(gameData, sourceCard.getId());
        if (graveyardOwnerId == null
                || !entry.isSourceCardGraveyardStay(gameData.graveyardEntryVersion(sourceCard.getId()))) {
            return;
        }
        UUID ownerId = sourceCard.getOwnerId() != null ? sourceCard.getOwnerId() : graveyardOwnerId;
        permanentRemovalService.removeCardFromGraveyardByIdForExile(gameData, sourceCard.getId());
        exileService.exileCard(gameData, ownerId, sourceCard);
        haunt(gameData, sourceCard, ownerId, target);
    }

    /** The exiled {@code card} haunts {@code target}, and returns when that creature leaves the battlefield. */
    private void haunt(GameData gameData, Card card, UUID ownerId, Permanent target) {
        gameData.hauntingCardToPermanentId.put(card.getId(), target.getId());
        gameData.addExileReturnOnPermanentLeave(target.getId(), new PendingExileReturn(card, ownerId));
        gameLogService.append(gameData,
                GameLog.builder().card(card).text(" is exiled haunting ")
                .ref(FaceDownVisibility.ref(gameData, target)).text(".").build());
    }

    private UUID targetId(StackEntry entry, CardEffect effect) {
        List<UUID> targets = entry.targetsForEffect(effect);
        return targets.isEmpty() ? entry.getTargetId() : targets.getFirst();
    }
}
