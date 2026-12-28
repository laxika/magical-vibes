package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantRandomKeywordEffect;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;


@Component
@RequiredArgsConstructor
public class GrantRandomKeywordEffectHandler implements NormalEffectHandlerBean {

    private final GrantKeywordEffectHandler grantKeywordEffectHandler;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return GrantRandomKeywordEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        GrantRandomKeywordEffect randomEffect = (GrantRandomKeywordEffect) effect;
        grantKeywordEffectHandler.resolve(gameData, entry,
                new GrantKeywordEffect(gameData.random.pick(randomEffect.options()), randomEffect.subject()));
    }
}
