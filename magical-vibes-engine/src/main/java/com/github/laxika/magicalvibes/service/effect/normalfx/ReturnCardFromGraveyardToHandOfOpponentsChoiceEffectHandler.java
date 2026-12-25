package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardToHandOfOpponentsChoiceEffect;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;


/** Resolves a graveyard return whose target was selected by an opponent. */
@Component
@RequiredArgsConstructor
public class ReturnCardFromGraveyardToHandOfOpponentsChoiceEffectHandler implements NormalEffectHandlerBean {

    private final ReturnCardFromGraveyardEffectHandler returnCardFromGraveyardEffectHandler;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnCardFromGraveyardToHandOfOpponentsChoiceEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        ReturnCardFromGraveyardToHandOfOpponentsChoiceEffect choiceEffect =
                (ReturnCardFromGraveyardToHandOfOpponentsChoiceEffect) effect;
        returnCardFromGraveyardEffectHandler.resolve(gameData, entry,
                ReturnCardFromGraveyardEffect.builder()
                        .destination(com.github.laxika.magicalvibes.model.GraveyardChoiceDestination.HAND)
                        .filter(choiceEffect.filter())
                        .targetGraveyard(true)
                        .build());
    }
}
