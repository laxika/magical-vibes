package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenForPlayerEffect;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;

/**
 * Creates an engine-built follow-up's tokens for the fixed player it names, through the same path as
 * {@code CreateTokenEffect}: that player is offered their "first time you would create tokens" replacements, an
 * investigation is that player's, and the tokens are that player's (CR 111.2).
 */
@Component
@RequiredArgsConstructor
public class CreateTokenForPlayerEffectHandler implements NormalEffectHandlerBean {

    private final CreateTokenEffectHandler createTokenEffectHandler;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return CreateTokenForPlayerEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        CreateTokenForPlayerEffect createToken = (CreateTokenForPlayerEffect) effect;
        if (!gameData.playerIds.contains(createToken.playerId())) {
            return;
        }
        createTokenEffectHandler.resolveForController(gameData, entry, createToken.token(), createToken.playerId());
    }
}
