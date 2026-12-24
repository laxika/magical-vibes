package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Pays {@link ForageCost}: "exile three cards from your graveyard or sacrifice a Food" (CR 701.61a), the payer choosing
 * which by the objects they name, either one Food or the three graveyard cards. Each way is paid as its own cost type
 * is: the Food by {@link SacrificePermanentCostHandler}, the cards by {@link ExileCardsFromGraveyardCostHandler} as one
 * graveyard-leave batch; then the payer has foraged, which raises the foraged event.
 */
@Component
public class ForageCostHandler implements CostHandler<ForageCost> {

    private final SacrificePermanentCostHandler sacrificeHandler;
    private final ExileCardsFromGraveyardCostHandler graveyardHandler;

    public ForageCostHandler(SacrificePermanentCostHandler sacrificeHandler,
                             ExileCardsFromGraveyardCostHandler graveyardHandler) {
        this.sacrificeHandler = sacrificeHandler;
        this.graveyardHandler = graveyardHandler;
    }

    @Override
    public Class<ForageCost> costType() {
        return ForageCost.class;
    }

    /** The "sacrifice a Food" way of {@code cost}. */
    public static SacrificePermanentCost foodSacrifice(ForageCost cost) {
        return new SacrificePermanentCost(cost.consumedPermanentFilter(), "a Food", false);
    }

    /** The "exile three cards from your graveyard" way of {@code cost}. */
    public static ExileCardsFromGraveyardCost graveyardExile(ForageCost cost) {
        return new ExileCardsFromGraveyardCost(cost.consumedGraveyardCardCount(), null);
    }

    /** Whether the payer could forage by sacrificing a Food. */
    public boolean canSacrificeFood(CostContext context, ForageCost cost) {
        return sacrificeHandler.canPay(context, foodSacrifice(cost), 0);
    }

    /** Whether the payer could forage by exiling three cards from their graveyard. */
    public boolean canExileGraveyardCards(CostContext context, ForageCost cost) {
        return graveyardHandler.canPay(context, graveyardExile(cost), 0);
    }

    @Override
    public boolean canPay(CostContext context, ForageCost cost, int xValue) {
        return canSacrificeFood(context, cost) || canExileGraveyardCards(context, cost);
    }

    /** The Foods that could be sacrificed and the graveyard cards that could be exiled. */
    @Override
    public CostObjects candidates(CostContext context, ForageCost cost, int xValue) {
        return new CostObjects(sacrificeHandler.candidates(context, foodSacrifice(cost), 0).permanentIds(), List.of(),
                graveyardHandler.candidates(context, graveyardExile(cost), 0).graveyardCards());
    }

    @Override
    public Optional<GameText> check(CostContext context, ForageCost cost, int xValue, CostObjects objects) {
        boolean food = !objects.permanentIds().isEmpty();
        boolean graveyard = !objects.graveyardCards().isEmpty();
        String spell = context.purpose() == CostPurpose.SPELL_CAST && context.source() != null
                ? " to cast " + context.source().getName() : "";
        if (food && graveyard) {
            return Optional.of(GameText.plain("Choose only one way to forage" + spell));
        }
        if (food) {
            Optional<GameText> refusal = sacrificeHandler.check(context, foodSacrifice(cost), 0, objects);
            if (refusal.isPresent()) {
                return refusal;
            }
        } else if (graveyard) {
            if (objects.graveyardCards().size() != cost.consumedGraveyardCardCount()) {
                return Optional.of(GameText.plain("Must exile exactly " + cost.consumedGraveyardCardCount()
                        + " cards from your graveyard to forage"));
            }
            Optional<GameText> refusal = graveyardHandler.check(context, graveyardExile(cost), 0, objects);
            if (refusal.isPresent()) {
                return refusal;
            }
        } else {
            return Optional.of(GameText.plain("Must forage" + spell));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, ForageCost cost, int xValue, CostObjects objects) {
        PaidCost paid = objects.permanentIds().isEmpty()
                ? graveyardHandler.pay(context, graveyardExile(cost), 0, objects)
                : sacrificeHandler.pay(context, foodSacrifice(cost), 0, objects);
        ActionEvents.foraged(context.gameData(), context.payerId());
        return paid;
    }
}
