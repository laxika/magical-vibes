package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrRevealCreatureCardCost;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.CardRevealService;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Pays {@link ChooseCreatureOrRevealCreatureCardCost}: a creature the payer controls is chosen, or a creature card of
 * their hand is revealed. Its power is the X.
 */
@Component
public class ChooseCreatureOrRevealCreatureCardCostHandler
        extends PermanentOrHandCardCostHandler<ChooseCreatureOrRevealCreatureCardCost> {

    private final GameQueryService gameQueryService;
    private final CardRevealService cardRevealService;
    private final GameLogService gameLogService;

    public ChooseCreatureOrRevealCreatureCardCostHandler(PermanentMovePaymentSupport permanents,
                                                         HandCardPaymentSupport hand,
                                                         @Lazy GameQueryService gameQueryService,
                                                         @Lazy CardRevealService cardRevealService,
                                                         @Lazy GameLogService gameLogService) {
        super(permanents, hand);
        this.gameQueryService = gameQueryService;
        this.cardRevealService = cardRevealService;
        this.gameLogService = gameLogService;
    }

    @Override
    public Class<ChooseCreatureOrRevealCreatureCardCost> costType() {
        return ChooseCreatureOrRevealCreatureCardCost.class;
    }

    @Override
    protected PermanentPredicate permanentFilter(ChooseCreatureOrRevealCreatureCardCost cost) {
        return new PermanentIsCreaturePredicate();
    }

    @Override
    protected CardPredicate cardFilter(ChooseCreatureOrRevealCreatureCardCost cost) {
        return new CardTypePredicate(CardType.CREATURE);
    }

    @Override
    protected String demand(ChooseCreatureOrRevealCreatureCardCost cost) {
        return "choose a creature you control or reveal a creature card from your hand";
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, ChooseCreatureOrRevealCreatureCardCost cost,
                                           int xValue) {
        return Optional.of(CostQuestion.exactly(1, candidates(context, cost, xValue), "a creature you control",
                "or a creature card in your hand to reveal"));
    }

    @Override
    public PaidCost pay(CostContext context, ChooseCreatureOrRevealCreatureCardCost cost, int xValue,
                        CostObjects objects) {
        GameData gameData = context.gameData();
        if (!objects.handCards().isEmpty()) {
            Card revealed = objects.handCards().getFirst();
            RevealCardFromHandCostHandler.reveal(context, List.of(revealed), cardRevealService, gameLogService);
            Integer power = gameQueryService.getEffectiveCardPower(gameData, revealed);
            return new PaidCost(List.of(revealed), List.of(), power == null ? 0 : Math.max(0, power));
        }
        Permanent chosen = gameQueryService.findPermanentById(gameData, objects.permanentIds().getFirst());
        gameLogService.append(gameData, context.endLogLine(GameLog.builder()
                .text(PermanentMovePaymentSupport.payerName(context) + " chooses ").card(chosen.getCard())).build());
        return new PaidCost(List.of(), List.of(chosen.getId()),
                Math.max(0, gameQueryService.getEffectivePower(gameData, chosen)));
    }
}
