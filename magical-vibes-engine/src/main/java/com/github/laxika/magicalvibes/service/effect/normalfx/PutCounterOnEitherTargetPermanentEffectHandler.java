package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.PermanentChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnEitherTargetPermanentEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class PutCounterOnEitherTargetPermanentEffectHandler implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final SimultaneousCounterSupport simultaneousCounterSupport;
    private final PlayerInputService playerInputService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutCounterOnEitherTargetPermanentEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        PutCounterOnEitherTargetPermanentEffect counterEffect =
                (PutCounterOnEitherTargetPermanentEffect) effect;
        boolean tokens = counterEffect.tokenIds() != null;
        List<UUID> targetIds = (tokens ? counterEffect.tokenIds() : entry.targetsForEffect(effect)).stream()
                .filter(targetId -> gameQueryService.findPermanentById(gameData, targetId) != null)
                .toList();
        if (tokens) {
            targetIds = gameQueryService.choosablePermanentIds(gameData, targetIds);
        }
        if (targetIds.isEmpty()) {
            return;
        }

        if (targetIds.size() == 1) {
            placeCounter(gameData, entry, targetIds.getFirst(), counterEffect.counterType(), entry.getControllerId());
            return;
        }

        gameData.interaction.setPermanentChoiceContext(new PermanentChoiceContext.PutCounterOnEitherTarget(
                entry.getCard(), entry.getControllerId(), counterEffect.counterType(), targetIds));
        playerInputService.beginPermanentChoice(gameData, entry.getControllerId(), targetIds,
                "Choose a " + (tokens ? "token" : "creature") + " to receive a "
                        + counterEffect.counterType().name().toLowerCase() + " counter.");
    }

    /** Puts the counter on the chosen permanent, once its replacements are ordered (CR 616.1). */
    public void completeChoice(GameData gameData, UUID permanentId,
                               PermanentChoiceContext.PutCounterOnEitherTarget context) {
        placeCounter(gameData, gameData.pendingEffectResolutionEntry, permanentId, context.counterType(),
                context.controllerId());
    }

    private void placeCounter(GameData gameData, StackEntry entry, UUID permanentId, CounterType counterType,
                              UUID placerId) {
        Permanent target = gameQueryService.findPermanentById(gameData, permanentId);
        if (target != null) {
            simultaneousCounterSupport.putOn(gameData, entry, target, counterType, 1, placerId);
        }
    }
}
