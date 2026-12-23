package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopiesOfAttachedAurasAndEquipmentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Copies the source's attached Auras and Equipment onto the first token created by the resolution. */
@Component
@RequiredArgsConstructor
@Slf4j
public class CreateTokenCopiesOfAttachedAurasAndEquipmentEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final TokenCopySupport tokenCopySupport;
    private final EquipSupport equipSupport;
    private final GameLogService gameLogService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenCopiesOfAttachedAurasAndEquipmentEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        Permanent liveSource = entry.getSourcePermanentId() == null
                ? null : gameQueryService.findPermanentById(gameData, entry.getSourcePermanentId());
        // The source may have left the battlefield in response: its attachments as it left (last known
        // information) are still copied.
        Permanent source = liveSource != null ? liveSource : entry.getSourcePermanentSnapshot();
        if (source == null || entry.getCreatedPermanentIds().isEmpty()) {
            return;
        }

        Permanent host = gameQueryService.findPermanentById(gameData, entry.getCreatedPermanentIds().getFirst());
        if (host == null) {
            return;
        }

        List<Permanent> attached = new ArrayList<>();
        gameData.forEachPermanent((controllerId, permanent) -> {
            boolean attachedToSource = permanent.isAttached()
                    ? source.getId().equals(permanent.getAttachedTo())
                    : liveSource == null && source.getId().equals(permanent.getLastAttachedTo());
            if (attachedToSource
                    && (permanent.getCard().isAura()
                    || gameQueryService.hasEffectiveSubtype(gameData, permanent, CardSubtype.EQUIPMENT))) {
                attached.add(permanent);
            }
        });
        if (attached.isEmpty()) {
            return;
        }

        UUID hostId = host.getId();
        tokenCopySupport.createTokenCopiesAttachedToThen(
                gameData,
                entry,
                attached.stream().map(Permanent::getCard).toList(),
                source,
                entry.getControllerId(),
                new CreateTokenCopyOfTargetPermanentEffect(),
                Collections.nCopies(attached.size(), host),
                (game, tokens) -> attachCopies(game, tokens, hostId));
    }

    /**
     * Attaches the Equipment copies to the host once every token of the creation event has entered; the Aura copies
     * already entered attached to it.
     */
    private void attachCopies(GameData gameData, List<Permanent> tokens, UUID hostId) {
        Permanent host = gameQueryService.findPermanentById(gameData, hostId);
        if (host == null) {
            return;
        }
        // Every Equipment copy is judged before any is attached: they are attached together (CR 608.2f).
        List<EquipSupport.Attachment> equipment = new ArrayList<>();
        for (Permanent token : tokens) {
            Permanent copy = gameQueryService.findPermanentById(gameData, token.getId());
            if (copy == null) {
                continue;
            }
            if (copy.getCard().isAura()) {
                if (hostId.equals(copy.getAttachedTo())) {
                    logAttachment(gameData, copy, host);
                }
            } else if (equipSupport.canAttachEquipment(gameData, copy, host)) {
                equipment.add(new EquipSupport.Attachment(copy, hostId));
            }
        }
        for (EquipSupport.Attachment moved : equipSupport.attachTogether(gameData, equipment)) {
            logAttachment(gameData, moved.attachment(), host);
        }
    }

    private void logAttachment(GameData gameData, Permanent attachment, Permanent host) {
        gameLogService.append(gameData,
                GameLog.cardTextCard(attachment.getCard(), " is now attached to ", host.getCard(), "."));
        log.info("Game {} - {} attached to {}", gameData.id,
                attachment.getCard().getName(), host.getCard().getName());
    }
}
