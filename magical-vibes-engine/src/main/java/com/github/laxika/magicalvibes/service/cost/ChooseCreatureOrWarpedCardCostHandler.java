package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.effect.ChooseCreatureOrWarpedCardCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pays {@link ChooseCreatureOrWarpedCardCost}: a creature the payer controls or a face-up warped creature card they own
 * in exile is chosen; neither moves.
 */
@Component
public class ChooseCreatureOrWarpedCardCostHandler implements CostHandler<ChooseCreatureOrWarpedCardCost> {

    private static final PermanentPredicate CREATURE = new PermanentIsCreaturePredicate();

    private final PermanentMovePaymentSupport support;
    private final GameQueryService gameQueryService;

    public ChooseCreatureOrWarpedCardCostHandler(PermanentMovePaymentSupport support,
                                                 @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<ChooseCreatureOrWarpedCardCost> costType() {
        return ChooseCreatureOrWarpedCardCost.class;
    }

    @Override
    public boolean canPay(CostContext context, ChooseCreatureOrWarpedCardCost cost, int xValue) {
        return !candidates(context, cost, xValue).isEmpty();
    }

    @Override
    public CostObjects candidates(CostContext context, ChooseCreatureOrWarpedCardCost cost, int xValue) {
        GameData gameData = context.gameData();
        List<Card> warped = new ArrayList<>();
        synchronized (gameData.exiledCards) {
            for (ExiledCardEntry exiled : gameData.exiledCards) {
                if (context.payerId().equals(exiled.ownerId()) && !exiled.faceDown()
                        && gameQueryService.cardHasType(exiled.card(), CardType.CREATURE, gameData)
                        && gameData.isWarpedExileStay(exiled.card().getId())) {
                    warped.add(exiled.card());
                }
            }
        }
        return new CostObjects(support.candidateIds(context, CREATURE, false, false), List.of(), List.of(), warped);
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, ChooseCreatureOrWarpedCardCost cost, int xValue) {
        return Optional.of(CostQuestion.exactly(1, candidates(context, cost, xValue), "a creature you control",
                "or a warped creature card you own in exile"));
    }

    @Override
    public Optional<GameText> check(CostContext context, ChooseCreatureOrWarpedCardCost cost, int xValue,
                                    CostObjects objects) {
        String must = "Must choose a creature you control or a warped creature card you own in exile"
                + PermanentTapPaymentSupport.forWhat(context);
        if (objects.size() != 1 || !candidates(context, cost, xValue).exiledCards().containsAll(objects.exiledCards())) {
            return Optional.of(GameText.plain(must));
        }
        return support.check(context, objects.permanentIds(), false, support.choosable(context, CREATURE, false),
                must);
    }

    @Override
    public PaidCost pay(CostContext context, ChooseCreatureOrWarpedCardCost cost, int xValue, CostObjects objects) {
        return new PaidCost(objects.exiledCards(), objects.permanentIds(), null);
    }
}
