package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.effect.normalfx.ChosenCardsEffectHandlerBean;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** The step that asked goes on with the chosen cards, in the handler of its effect. */
@Component
public class ChosenCardsEffectContinuation implements CardChoiceContinuation<CardChoiceContext.ForEffect> {

    private final Map<Class<? extends CardEffect>, ChosenCardsEffectHandlerBean> handlers;

    public ChosenCardsEffectContinuation(List<ChosenCardsEffectHandlerBean> handlers) {
        this.handlers = handlers.stream().collect(Collectors.toUnmodifiableMap(
                ChosenCardsEffectHandlerBean::handledEffect, Function.identity()));
    }

    @Override
    public Set<Class<? extends CardChoiceContext.ForEffect>> contextTypes() {
        return Set.of(CardChoiceContext.ForEffect.class);
    }

    @Override
    public void validate(GameData gameData, Player player, CardChoiceContext.ForEffect context, List<Card> cards) {
        handler(context.effect()).validate(gameData, gameData.pendingEffectResolutionEntry, context.effect(), cards);
    }

    @Override
    public boolean killsBeforeChangingAnything(CardChoiceContext.ForEffect context, List<Card> cards) {
        return handler(context.effect()).killsBeforeChangingAnything();
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext.ForEffect context, List<Card> cards) {
        return handler(context.effect()).completeCards(
                gameData, gameData.pendingEffectResolutionEntry, player, context.effect(), cards);
    }

    private ChosenCardsEffectHandlerBean handler(CardEffect effect) {
        ChosenCardsEffectHandlerBean handler = handlers.get(effect.getClass());
        if (handler == null) {
            throw new IllegalStateException("No handler takes the cards chosen for " + effect.getClass().getName());
        }
        return handler;
    }
}
