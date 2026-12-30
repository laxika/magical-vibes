package com.github.laxika.magicalvibes.service.effect;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class LoyaltyDamageReplacementHandlerRegistry {

    private final List<LoyaltyDamageReplacementHandler> handlers;
    private final GameQueryService gameQueryService;

    public LoyaltyDamageReplacementHandlerRegistry(List<LoyaltyDamageReplacementHandler> handlerBeans,
                                                   GameQueryService gameQueryService) {
        this.handlers = handlerBeans;
        this.gameQueryService = gameQueryService;
    }

    public int apply(GameData gameData, Permanent target, int damage) {
        if (damage <= 0) return damage;

        int result = damage;
        for (LoyaltyDamageReplacementHandler handler : handlers) {
            for (var active : gameQueryService.staticAbilitiesInForce().all(gameData, handler.handledEffect())) {
                if (active.permanent() != null) {
                    result = handler.apply(gameData, active.permanent(), target, result);
                }
            }
        }
        return result;
    }
}
