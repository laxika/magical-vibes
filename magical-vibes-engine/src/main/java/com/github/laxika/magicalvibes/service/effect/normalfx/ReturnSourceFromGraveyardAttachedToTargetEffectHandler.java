package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnSourceFromGraveyardAttachedToTargetEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReturnSourceFromGraveyardAttachedToTargetEffectHandler implements NormalEffectHandlerBean {

    private final BattlefieldEntryService battlefieldEntryService;
    private final PermanentRemovalService permanentRemovalService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnSourceFromGraveyardAttachedToTargetEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID auraCardId = entry.getSourceObjectCardId();
        UUID auraOwnerId = entry.getControllerId();
        UUID targetId = entry.getTargetId();

        Permanent target = targetId != null ? gameQueryService.findPermanentById(gameData, targetId) : null;
        if (target == null || !gameQueryService.isCreature(gameData, target)) {
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                    "'s ability fizzles (no legal creature to attach to)."));
            log.info("Game {} - {} fizzles, attach target missing or not a creature",
                    gameData.id, entry.getCard().getName());
            return;
        }

        Card auraCard = gameQueryService.findCardInGraveyardById(gameData, auraCardId);
        if (auraCard == null || !entry.isSourceCardGraveyardStay(gameData.graveyardEntryVersion(auraCardId))) {
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                    "'s ability fizzles (card not in graveyard)."));
            log.info("Game {} - {} not found in graveyard, ability fizzles",
                    gameData.id, entry.getCard().getName());
            return;
        }

        if (gameQueryService.isCardBlockedFromEnteringFromZone(gameData, auraCard, Zone.GRAVEYARD)) {
            gameLogService.append(gameData, GameLog.cardThen(auraCard,
                    " can't enter the battlefield and stays in the graveyard."));
            return;
        }
        permanentRemovalService.removeCardFromGraveyardById(gameData, auraCardId);

        Permanent auraPerm = new Permanent(auraCard, Zone.GRAVEYARD);
        auraPerm.setAttachedTo(target.getId());
        battlefieldEntryService.enterBattlefield(gameData, auraOwnerId, auraPerm);
        // "Craving of Yeenoghu perpetually gains ..." after the return is about the returned permanent (CR 400.7j).
        entry.rememberReturnedPermanent(auraPerm.getId());

        String ownerName = gameData.playerIdToName.get(auraOwnerId);
        gameLogService.append(gameData, GameLog.builder()
                .card(auraCard)
                .text(" returns to the battlefield attached to ")
                .card(target.getCard())
                .text(" under " + ownerName + "'s control.")
                .build());
        log.info("Game {} - {} returns attached to {}", gameData.id, auraCard.getName(), target.getCard().getName());
    }
}
