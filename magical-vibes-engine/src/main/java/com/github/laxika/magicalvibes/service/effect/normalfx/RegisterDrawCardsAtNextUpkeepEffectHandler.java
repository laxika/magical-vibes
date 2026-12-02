package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.TemporaryGlobalTriggeredAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.DelayedReferents;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDrawCardsAtNextUpkeepEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class RegisterDrawCardsAtNextUpkeepEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return RegisterDrawCardsAtNextUpkeepEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (RegisterDrawCardsAtNextUpkeepEffect) effect;
        UUID drawerId = findTargetGraveyardOwnerId(gameData, entry);
        if (drawerId == null) {
            return;
        }
        // It waits for the next upkeep of a later turn, whoever's it is; its controller is the ability's, whoever draws
        // (CR 603.7e), and the drawer is bound to it as its non-targeting player.
        gameData.temporaryGlobalTriggeredAbilities.add(TemporaryGlobalTriggeredAbility.atNextStep(
                entry.getControllerId(), entry.getCard(),
                new TriggeredAbility(Triggers.upkeep(ActivePlayer.ANY),
                        new DrawCardEffect(e.count(), Subjects.triggeringPlayer())),
                entry.getSourcePermanentId(), null, drawerId, DelayedReferents.NONE.afterTurn(gameData.turnNumber)));
        log.info("Game {} - {} registers delayed draw of {} at next upkeep", gameData.id,
                gameData.playerIdToName.get(drawerId), e.count());
    }

    /**
     * Owner of the graveyard holding this entry's first still-present targeted card, or null when
     * every chosen target has left its graveyard. With zero targets chosen a player is still chosen
     * (Lodestone Bauble ruling), which defaults to the entry's player target or else its controller.
     */
    private UUID findTargetGraveyardOwnerId(GameData gameData, StackEntry entry) {
        List<UUID> targetCardIds = entry.getTargetCardIds();
        if (targetCardIds == null) {
            return null;
        }
        if (targetCardIds.isEmpty()) {
            return entry.getTargetId() != null && gameData.playerIds.contains(entry.getTargetId())
                    ? entry.getTargetId() : entry.getControllerId();
        }
        for (UUID cardId : targetCardIds) {
            UUID ownerId = gameQueryService.findGraveyardOwnerById(gameData, cardId);
            if (ownerId != null) {
                return ownerId;
            }
        }
        return null;
    }
}
