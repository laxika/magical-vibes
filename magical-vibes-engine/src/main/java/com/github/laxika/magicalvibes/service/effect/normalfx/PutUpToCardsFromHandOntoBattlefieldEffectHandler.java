package com.github.laxika.magicalvibes.service.effect.normalfx;

import java.util.List;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutUpToCardsFromHandOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PutUpToCardsFromHandOntoBattlefieldEffectHandler implements ChosenCardsEffectHandlerBean {

    private final PutUpToCardsFromHandOntoBattlefieldSupport support;
    private final AmountEvaluationService amountEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutUpToCardsFromHandOntoBattlefieldEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        PutUpToCardsFromHandOntoBattlefieldEffect putEffect =
                (PutUpToCardsFromHandOntoBattlefieldEffect) effect;
        int maxCount = Math.max(0, amountEvaluationService.evaluate(gameData, putEffect.maxCount(),
                AmountContext.forStackEntry(entry, null)));
        support.beginChoice(gameData, entry, putEffect, putEffect.predicate(), maxCount, false, putEffect.tapped());
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        support.applyPutChoice(gameData, entry, player.getId(), cards, false,
                ((PutUpToCardsFromHandOntoBattlefieldEffect) effect).tapped());
        return Epilogue.FINISH;
    }
}
