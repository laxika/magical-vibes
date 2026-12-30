package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.CostKey;
import com.github.laxika.magicalvibes.model.CostPayment;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.ability.AbilityActivationPipeline;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** The chosen cards pay a cost of the activation that stopped to ask for them, which is then made again. */
@Component
public class ActivationCostContinuation implements CardChoiceContinuation<CardChoiceContext.ActivationCost> {

    private final ObjectProvider<AbilityActivationPipeline> abilityActivationPipeline;

    public ActivationCostContinuation(ObjectProvider<AbilityActivationPipeline> abilityActivationPipeline) {
        this.abilityActivationPipeline = abilityActivationPipeline;
    }

    @Override
    public Set<Class<? extends CardChoiceContext.ActivationCost>> contextTypes() {
        return Set.of(CardChoiceContext.ActivationCost.class);
    }

    @Override
    public void validate(GameData gameData, Player player, CardChoiceContext.ActivationCost context,
                         List<Card> chosen) {
        abilityActivationPipeline.getObject().requireAnswerPays(gameData, player,
                payment(chosen));
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, CardChoiceContext.ActivationCost context,
                          List<Card> chosen) {
        abilityActivationPipeline.getObject().answerCost(gameData, player, payment(chosen));
        return Epilogue.NONE;
    }

    private static Function<CostKey, CostPayment> payment(List<Card> chosen) {
        return key -> CostPayment.cardIds(key, chosen.stream().map(Card::getId).toList());
    }
}
