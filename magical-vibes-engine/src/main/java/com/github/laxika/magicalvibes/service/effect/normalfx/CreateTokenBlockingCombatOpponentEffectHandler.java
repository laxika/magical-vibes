package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenBlockingCombatOpponentEffect;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.combat.block.CombatBlockService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CreateTokenBlockingCombatOpponentEffectHandler implements NormalEffectHandlerBean, GoesOnAfterCreation {

    private final GameQueryService gameQueryService;
    private final CombatBlockService combatBlockService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenBlockingCombatOpponentEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        CreateTokenEffectHandler.createThenGoOn(entry, ((CreateTokenBlockingCombatOpponentEffect) effect).token(),
                effect);
    }

    @Override
    public void goOnAfterCreation(GameData gameData, StackEntry entry, CardEffect effect, List<UUID> createdIds) {
        Permanent attacker = gameQueryService.findPermanentById(gameData, entry.getTargetId());
        if (attacker == null) {
            return;
        }
        for (UUID createdId : createdIds) {
            Permanent token = gameQueryService.findPermanentById(gameData, createdId);
            combatBlockService.markTokenAsBlocking(gameData, token, attacker);
        }
    }
}
