package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.PreventDamageByRemovingCountersOrSacrificeEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.DestructionSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class DamagePreventionReplacementSupport {

    private final GameQueryService gameQueryService;
    private final ObjectProvider<DestructionSupport> destructionSupportProvider;

    /**
     * Whether {@link #applyDamageToPermanentByRemovingCountersOrSacrificing} would replace
     * {@code damage} to {@code permanent}.
     */
    public boolean removesCountersOrSacrificesForDamage(GameData gameData, Permanent permanent, int damage) {
        PreventDamageByRemovingCountersOrSacrificeEffect effect = activeEffect(gameData, permanent, damage);
        return effect != null && (permanent.getCounterCount(effect.counterType()) >= damage
                || !gameQueryService.cantBeSacrificed(gameData, permanent)
                && gameQueryService.findPermanentController(gameData, permanent.getId()) != null);
    }

    /**
     * Whether {@link #applyDamageToPermanentByRemovingCountersOrSacrificing} would sacrifice {@code permanent}
     * for {@code damage} (it has too few counters to remove), without changing the game.
     */
    public boolean sacrificesForDamage(GameData gameData, Permanent permanent, int damage) {
        PreventDamageByRemovingCountersOrSacrificeEffect effect = activeEffect(gameData, permanent, damage);
        return effect != null && permanent.getCounterCount(effect.counterType()) < damage
                && !gameQueryService.cantBeSacrificed(gameData, permanent)
                && gameQueryService.findPermanentController(gameData, permanent.getId()) != null;
    }

    private PreventDamageByRemovingCountersOrSacrificeEffect activeEffect(GameData gameData, Permanent permanent,
                                                                          int damage) {
        if (damage <= 0 || permanent == null
                || !gameQueryService.hasActiveStaticEffect(
                gameData, permanent, PreventDamageByRemovingCountersOrSacrificeEffect.class)) {
            return null;
        }
        return permanent.getCard().getStaticEffects().stream()
                .filter(PreventDamageByRemovingCountersOrSacrificeEffect.class::isInstance)
                .map(PreventDamageByRemovingCountersOrSacrificeEffect.class::cast)
                .findFirst()
                .orElse(null);
    }

    /** Applies a permanent's damage replacement that consumes counters or sacrifices it. */
    public boolean applyDamageToPermanentByRemovingCountersOrSacrificing(
            GameData gameData, Permanent permanent, int damage) {
        PreventDamageByRemovingCountersOrSacrificeEffect effect = activeEffect(gameData, permanent, damage);
        if (effect == null) {
            return false;
        }

        int counters = permanent.getCounterCount(effect.counterType());
        if (counters >= damage) {
            permanent.setCounterCount(effect.counterType(), counters - damage);
            gameData.reportCountersRemoved(permanent);
            return true;
        }

        if (gameQueryService.cantBeSacrificed(gameData, permanent)) {
            return false;
        }
        UUID controllerId = gameQueryService.findPermanentController(gameData, permanent.getId());
        if (controllerId == null) {
            return false;
        }
        destructionSupportProvider.getObject().sacrificeAndLog(gameData, permanent, controllerId);
        return true;
    }
}
