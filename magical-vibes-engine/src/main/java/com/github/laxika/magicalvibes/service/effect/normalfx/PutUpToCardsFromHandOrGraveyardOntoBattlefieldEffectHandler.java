package com.github.laxika.magicalvibes.service.effect.normalfx;

import java.util.List;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutUpToCardsFromHandOrGraveyardOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.input.choice.Epilogue;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PutUpToCardsFromHandOrGraveyardOntoBattlefieldEffectHandler implements ChosenCardsEffectHandlerBean {

    private final PutUpToCardsFromHandOntoBattlefieldSupport support;
    private final AmountEvaluationService amountEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutUpToCardsFromHandOrGraveyardOntoBattlefieldEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        PutUpToCardsFromHandOrGraveyardOntoBattlefieldEffect putEffect =
                (PutUpToCardsFromHandOrGraveyardOntoBattlefieldEffect) effect;
        int maxCount = Math.max(0, amountEvaluationService.evaluate(gameData, putEffect.maxCount(),
                AmountContext.forStackEntry(entry, null)));
        support.beginChoice(gameData, entry, putEffect, putEffect.predicate(), maxCount, true, true);
    }

    @Override
    public Epilogue completeCards(GameData gameData, StackEntry entry, Player player, CardEffect effect,
                                  List<Card> cards) {
        support.applyPutChoice(gameData, entry, player.getId(), cards, true, true);
        return Epilogue.FINISH;
    }
}
