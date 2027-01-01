package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.service.battlefield.PermanentCopierService;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfEnteringPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Resolves a token copy of the permanent that caused an enter-the-battlefield trigger. */
@Component
@RequiredArgsConstructor
public class CreateTokenCopyOfEnteringPermanentEffectHandler implements NormalEffectHandlerBean {

    private final com.github.laxika.magicalvibes.service.battlefield.GameQueryService gameQueryService;
    private final com.github.laxika.magicalvibes.service.battlefield.PermanentCopierService permanentCopierService;
    private final TokenCopySupport tokenCopySupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenCopyOfEnteringPermanentEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var copyEffect = (CreateTokenCopyOfEnteringPermanentEffect) effect;
        UUID enteringPermanentId = entry.getTriggeringPermanentId();
        if (enteringPermanentId == null) {
            return;
        }
        var entering = gameQueryService.findPermanentById(gameData, enteringPermanentId);
        if (entering == null && entry.getAttachedPermanentSnapshot() != null
                && enteringPermanentId.equals(entry.getAttachedPermanentSnapshot().getId())) {
            entering = entry.getAttachedPermanentSnapshot();
        }
        if (entering == null && entry.lastKnownPermanentCard(enteringPermanentId) != null) {
            var lastKnownCard = entry.lastKnownPermanentCard(enteringPermanentId);
            var copied = PermanentCopierService.lastKnownCardToCopy(gameData, entry, enteringPermanentId,
                    lastKnownCard);
            entering = new com.github.laxika.magicalvibes.model.Permanent(
                    copied == lastKnownCard ? lastKnownCard.createCardCopy() : copied);
        }
        if (entering == null) {
            // The permanent left the battlefield: copy it as it last existed there (CR 608.2h).
            entering = departedSnapshot(gameData, entry, enteringPermanentId);
        }
        if (entering == null) return;
        UUID controllerId = entry.getControllerId();
        if (copyEffect.createForEnteringController()) {
            UUID enteringControllerId = gameQueryService.findPermanentController(gameData, enteringPermanentId);
            if (enteringControllerId == null) {
                enteringControllerId = entry.getTriggeringPermanentControllerId();
            }
            if (enteringControllerId != null) {
                controllerId = enteringControllerId;
            }
        }
        var options = CreateTokenCopyOfTargetPermanentEffect.ofTarget()
                .except(copyEffect.removeLegendary() ? CopyExceptions.notLegendary() : CopyExceptions.NONE);
        if (copyEffect.grantHaste()) {
            options = options.gainingHaste();
        }
        if (copyEffect.exileAtEndStep()) {
            options = options.exiledAtNextEndStep();
        }
        if (copyEffect.sacrificeAtEndStep()) {
            options = options.sacrificedAtNextEndStep();
        }
        if (copyEffect.trackWithSource()) {
            options = options.rememberedBySource();
        }
        tokenCopySupport.createTokenCopies(gameData, entry,
                java.util.List.of(permanentCopierService.copiableCard(entering)), controllerId, options);
    }

    private static com.github.laxika.magicalvibes.model.Permanent departedSnapshot(GameData gameData, StackEntry entry,
                                                                                 UUID permanentId) {
        for (var snapshot : gameData.turnRecords.departedPermanentSnapshots.values()) {
            if (snapshot.getId().equals(permanentId)) {
                return snapshot;
            }
        }
        var triggering = entry.getTriggeringPermanentSnapshot();
        return triggering != null && triggering.getId().equals(permanentId) ? triggering : null;
    }
}
