package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChosenOpponentFollowUp;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOpponentGainsControlOfSourceEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves a non-targeting choice of opponent who gains control of the source permanent.
 */
@Component
@RequiredArgsConstructor
public class ChooseOpponentGainsControlOfSourceEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final ChosenOpponentSupport chosenOpponentSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ChooseOpponentGainsControlOfSourceEffect.class;
    }

    /**
     * Applies the static, as-entry form in the two-player engine, before any entry triggers fire. The permanent's own
     * replacement effect applies only if it would have its abilities on the battlefield (CR 614.12).
     */
    public UUID resolveEnteringController(GameData gameData, UUID intendedControllerId, Permanent permanent) {
        if (permanent.isFaceDown() || permanent.getCard().getStaticEffects().stream()
                .noneMatch(effect -> effect.getClass() == handledEffect())
                || gameQueryService.hasLostPrintedAbilitiesAsEntering(gameData, intendedControllerId, permanent)) {
            return intendedControllerId;
        }
        if (permanent.getRememberedTargetPlayerId() == null) {
            gameData.orderedPlayerIds.stream().filter(id -> !id.equals(intendedControllerId))
                    .findFirst().ifPresent(permanent::setRememberedTargetPlayerId);
        }
        return permanent.getRememberedTargetPlayerId() != null
                ? permanent.getRememberedTargetPlayerId() : intendedControllerId;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID sourcePermanentId = entry.getSourcePermanentId();
        if (sourcePermanentId == null || gameQueryService.findPermanentById(gameData, sourcePermanentId) == null) {
            return;
        }

        chosenOpponentSupport.chooseThen(gameData, entry.getControllerId(), entry.getCard().getName(),
                new ChosenOpponentFollowUp.GainControlOfPermanents(List.of(sourcePermanentId),
                        entry.getCard().getName()));
    }
}
