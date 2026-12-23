package com.github.laxika.magicalvibes.service.effect.staticfx;

import lombok.RequiredArgsConstructor;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromCardTypesEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromImprintedCardTypesEffect;
import com.github.laxika.magicalvibes.service.effect.StaticBonusAccumulator;
import com.github.laxika.magicalvibes.service.effect.StaticEffectContext;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

@Component
@RequiredArgsConstructor
public class ProtectionFromImprintedCardTypesEffectHandler implements StaticEffectHandlerBean {

    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ProtectionFromImprintedCardTypesEffect.class;
    }

    @Override
    public boolean selfOnly() {
        return true;
    }

    @Override
    public void apply(StaticEffectContext context, CardEffect effect, StaticBonusAccumulator accumulator) {
        // Every card this permanent's abilities exiled still counts (several imprint triggers can each exile one), not
        // one it exiled before it became a copy (CR 607.1, 707.7).
        List<Card> imprintedCards = new ArrayList<>(context.gameData().getCardsExiledWith(context.sourceId(),
                context.sourceCard()));
        Card imprinted = context.gameData().getImprintedCard(context.sourceCard());
        if (imprinted != null && imprintedCards.stream().noneMatch(card -> card.getId().equals(imprinted.getId()))
                && context.gameData().findExiledCard(imprinted.getId()) != null) {
            imprintedCards.add(imprinted);
        }
        if (imprintedCards.isEmpty()) {
            return;
        }

        EnumSet<CardType> cardTypes = EnumSet.noneOf(CardType.class);
        for (Card card : imprintedCards) {
            cardTypes.addAll(gameQueryService.getCardTypes(card, context.gameData(), null));
        }
        accumulator.addGrantedEffect(new ProtectionFromCardTypesEffect(cardTypes));
    }
}
