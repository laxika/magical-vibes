package com.github.laxika.magicalvibes.service.effect.normalfx;

import java.util.Collections;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.MillControllerTwoRepeatIfSharedCardTypeThenDrawEffect;
import com.github.laxika.magicalvibes.service.DrawService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Resolves The Tale of Tamiyo's repeating mill-and-draw chapters. */
@Component
@RequiredArgsConstructor
public class MillControllerTwoRepeatIfSharedCardTypeThenDrawEffectHandler
        implements NormalEffectHandlerBean {

    private final GraveyardService graveyardService;
    private final DrawService drawService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return MillControllerTwoRepeatIfSharedCardTypeThenDrawEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        UUID controllerId = entry.getControllerId();
        while (true) {
            List<Card> milled = graveyardService.resolveMillPlayerAndReturnAllMilledCards(gameData, controllerId, 2);
            if (!twoMilledCardsShareACardType(gameData, milled)) {
                return;
            }
            drawService.resolveDrawCard(gameData, controllerId);
        }
    }

    private boolean twoMilledCardsShareACardType(GameData gameData, List<Card> milled) {
        if (milled == null || milled.size() < 2) {
            return false;
        }
        for (int i = 0; i < milled.size(); i++) {
            for (int j = i + 1; j < milled.size(); j++) {
                if (!Collections.disjoint(gameQueryService.getCardTypes(milled.get(i), gameData, null),
                        gameQueryService.getCardTypes(milled.get(j), gameData, null))) {
                    return true;
                }
            }
        }
        return false;
    }
}
