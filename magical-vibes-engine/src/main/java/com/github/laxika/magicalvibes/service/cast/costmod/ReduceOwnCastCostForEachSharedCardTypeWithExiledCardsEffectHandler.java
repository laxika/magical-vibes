package com.github.laxika.magicalvibes.service.cast.costmod;

import lombok.RequiredArgsConstructor;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostForEachSharedCardTypeWithExiledCardsEffect;
import com.github.laxika.magicalvibes.service.cast.CostModificationContext;
import com.github.laxika.magicalvibes.service.cast.CostModificationHandlerBean;
import com.github.laxika.magicalvibes.service.cast.CostModificationSource;
import org.springframework.stereotype.Component;

import java.util.EnumSet;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class ReduceOwnCastCostForEachSharedCardTypeWithExiledCardsEffectHandler
        implements CostModificationHandlerBean {

    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReduceOwnCastCostForEachSharedCardTypeWithExiledCardsEffect.class;
    }

    @Override
    public int modifyCost(CostModificationContext context, CardEffect effect, CostModificationSource source) {
        if (source.sourcePermanent() == null || !source.controlledBy(context.castingPlayerId())) {
            return 0;
        }

        EnumSet<CardType> exiledCardTypes = EnumSet.noneOf(CardType.class);
        for (Card card : context.gameData().getCardsExiledWith(source.sourcePermanent().getId(),
                source.sourcePermanent().getCard())) {
            exiledCardTypes.addAll(gameQueryService.getCardTypes(card, context.gameData(), null));
        }

        Set<CardType> sharedCardTypes = gameQueryService.getCardTypes(context.spell(), context.gameData(), null);
        sharedCardTypes.retainAll(exiledCardTypes);
        return -sharedCardTypes.size();
    }
}
