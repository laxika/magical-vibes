package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnSourceFromGraveyardAttachedToEnteringCreatureEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.duration.DurationClock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReturnSourceFromGraveyardAttachedToEnteringCreatureEffectHandler implements NormalEffectHandlerBean {

    private final BattlefieldEntryService battlefieldEntryService;
    private final DurationClock durationClock;
    private final PermanentRemovalService permanentRemovalService;
    private final GameQueryService gameQueryService;
    private final GameLogService gameLogService;
    private final EquipSupport equipSupport;
    private final AuraAttachmentService auraAttachmentService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnSourceFromGraveyardAttachedToEnteringCreatureEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID sourceCardId = entry.getSourceObjectCardId();
        Card sourceCard = gameQueryService.findCardInGraveyardById(gameData, sourceCardId);
        // A card that left the graveyard and came back is a new object (CR 400.7).
        if (sourceCard == null || entry.sourceCardGraveyardEntryVersion() >= 0
                && gameData.graveyardEntryVersion(sourceCardId) != entry.sourceCardGraveyardEntryVersion()) {
            gameLogService.append(gameData, GameLog.cardThen(entry.getCard(),
                    "'s ability does nothing (card is no longer in the graveyard)."));
            return;
        }

        // "That creature" is the stack entry's triggering permanent, where it is now; none if it has left.
        Permanent enteringCreature = entry.getTriggeringPermanentId() == null
                ? null
                : gameQueryService.findPermanentById(gameData, entry.getTriggeringPermanentId());
        if (sourceCard.isAura() && (enteringCreature == null
                || !auraAttachmentService.canEnchant(gameData, sourceCard,
                        entry.getControllerId(), enteringCreature))) {
            return;
        }

        if (gameQueryService.isCardBlockedFromEnteringFromZone(gameData, sourceCard, Zone.GRAVEYARD)) {
            gameLogService.append(gameData, GameLog.cardThen(sourceCard,
                    " can't enter the battlefield and stays in the graveyard."));
            return;
        }
        permanentRemovalService.removeCardFromGraveyardById(gameData, sourceCardId);
        Permanent attachment = new Permanent(sourceCard, Zone.GRAVEYARD);
        if (sourceCard.isAura()) {
            attachment.setAttachedTo(enteringCreature.getId());
        }
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, entry.getControllerId(), attachment);

        boolean canAttach = enteringCreature != null && (sourceCard.isAura()
                ? auraAttachmentService.canEnchant(gameData, sourceCard, entry.getControllerId(), enteringCreature)
                : equipSupport.canAttachEquipment(gameData, attachment, enteringCreature));
        if (canAttach) {
            if (sourceCard.isAura()) {
                durationClock.sourceUnattached(gameData, attachment.getId());
                attachment.setAttachedTo(enteringCreature.getId());
                attachment.setTimestamp(gameData.nextTimestamp());
            } else {
                equipSupport.attachEquipment(gameData, attachment, enteringCreature);
            }
            gameLogService.append(gameData, GameLog.builder()
                    .card(sourceCard)
                    .text(" returns to the battlefield attached to ")
                    .card(enteringCreature.getCard())
                    .text(".")
                    .build());
            log.info("Game {} - {} returns attached to {}", gameData.id,
                    sourceCard.getName(), enteringCreature.getCard().getName());
        } else {
            gameLogService.append(gameData, GameLog.cardThen(sourceCard,
                    " returns to the battlefield unattached."));
            log.info("Game {} - {} returns to the battlefield unattached", gameData.id, sourceCard.getName());
        }
        battlefieldEntryService.processEntry(gameData, attachment);
    }
}
