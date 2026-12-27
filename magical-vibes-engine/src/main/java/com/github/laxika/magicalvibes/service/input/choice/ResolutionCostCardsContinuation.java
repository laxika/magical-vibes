package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/** The chosen graveyard cards pay the cost a resolving effect asked for, or one payment of it. */
@Component
@RequiredArgsConstructor
public class ResolutionCostCardsContinuation
        implements CardChoiceContinuation<CardChoiceContext.ResolutionCostPayment> {

    private final ObjectProvider<ResolutionCostPaymentService> resolutionCostPaymentService;

    @Override
    public Set<Class<? extends CardChoiceContext.ResolutionCostPayment>> contextTypes() {
        return Set.of(CardChoiceContext.ResolutionCostPayment.class);
    }

    @Override
    public void validate(GameData gameData, Player player, CardChoiceContext.ResolutionCostPayment context,
                         List<Card> chosen) {
        resolutionCostPaymentService.getObject().checkGraveyardCards(gameData, context, chosen);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext.ResolutionCostPayment context,
                          List<Card> chosen) {
        return resolutionCostPaymentService.getObject().completeGraveyardCards(gameData, player, context, chosen)
                ? Epilogue.FINISH : Epilogue.NEXT_PROMPT;
    }
}
