package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnSourceFromExileTransformedEffect;
import com.github.laxika.magicalvibes.service.battlefield.ExileAndReturnTransformedService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Resolves a craft ability's return of its source card from exile, the object its cost exiled (CR 400.7j): a card that
 * left exile and was exiled again is another object.
 */
@Component
@RequiredArgsConstructor
public class ReturnSourceFromExileTransformedEffectHandler implements NormalEffectHandlerBean {

    private final ExileAndReturnTransformedService exileAndReturnTransformedService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnSourceFromExileTransformedEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        if (entry.getCard() != null && entry.isSourceCardExileStay(
                gameData.exileEntryVersions.getOrDefault(entry.getSourceObjectCardId(), 0L))) {
            exileAndReturnTransformedService.returnTransformedFromExile(
                    gameData, entry.getSourceObjectCardId(), entry.getSourcePermanentId());
        }
    }
}
