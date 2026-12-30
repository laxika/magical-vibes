package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.effect.ForageCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.trigger.pipeline.ActionEvents;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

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

    /** The "exile three cards from your graveyard" way of foraging. */
    public static ExileCardsFromGraveyardCost graveyardExile() {
        return new ExileCardsFromGraveyardCost(ForageCost.GRAVEYARD_CARD_COUNT, null);
    }

    /** Whether the payer could forage by sacrificing a Food. */
    public boolean canSacrificeFood(CostContext context, ForageCost cost) {
        return sacrificeHandler.canPay(context, foodSacrifice(cost), 0);
    }

    /** Whether the payer could forage by exiling three cards from their graveyard. */
    public boolean canExileGraveyardCards(CostContext context, ForageCost cost) {
        return graveyardHandler.canPay(context, graveyardExile(), 0);
    }

    @Override
    public boolean canPay(CostContext context, ForageCost cost, int xValue) {
        return canSacrificeFood(context, cost) || canExileGraveyardCards(context, cost);
    }

    /** The Foods that could be sacrificed and the graveyard cards that could be exiled. */
    @Override
    public CostObjects candidates(CostContext context, ForageCost cost, int xValue) {
        return new CostObjects(sacrificeHandler.candidates(context, foodSacrifice(cost), 0).permanentIds(), List.of(),
                graveyardHandler.candidates(context, graveyardExile(), 0).graveyardCards());
    }

    @Override
    public Optional<GameText> cannotPay(CostContext context, ForageCost cost, int xValue) {
        return canPay(context, cost, xValue) ? Optional.empty()
                : Optional.of(GameText.plain("Cannot forage without a Food or three graveyard cards"));
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, ForageCost cost, int xValue) {
        CostObjects candidates = candidates(context, cost, xValue);
        Optional<CostQuestion> food = sacrificeHandler.question(context, foodSacrifice(cost), 0);
        Optional<CostQuestion> cards = graveyardHandler.question(context, graveyardExile(), 0);
        if (candidates.permanentIds().isEmpty()) {
            return cards;
        }
        if (candidates.graveyardCards().size() < ForageCost.GRAVEYARD_CARD_COUNT) {
            return food;
        }
        CostQuestion exile = cards.orElseThrow();
        CostQuestion sacrifice = food.orElseThrow();
        return Optional.of(new CostQuestion(candidates, 1, ForageCost.GRAVEYARD_CARD_COUNT, 0, null, 0,
                sacrifice.objects() + " " + sacrifice.use() + " or " + exile.objects(), exile.use()));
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
            if (objects.graveyardCards().size() != ForageCost.GRAVEYARD_CARD_COUNT) {
                return Optional.of(GameText.plain("Must exile exactly " + ForageCost.GRAVEYARD_CARD_COUNT
                        + " cards from your graveyard to forage"));
            }
            Optional<GameText> refusal = graveyardHandler.check(context, graveyardExile(), 0, objects);
            if (refusal.isPresent()) {
                return refusal;
            }
        } else {
            return Optional.of(GameText.plain("Must forage" + spell));
        }
        return Optional.empty();
    }

    @Override
    public List<UUID> sacrificed(CostContext context, ForageCost cost, CostObjects objects) {
        return objects.permanentIds();
    }

    @Override
    public PaidCost pay(CostContext context, ForageCost cost, int xValue, CostObjects objects) {
        PaidCost paid = objects.permanentIds().isEmpty()
                ? graveyardHandler.pay(context, graveyardExile(), 0, objects)
                : sacrificeHandler.pay(context, foodSacrifice(cost), 0, objects);
        ActionEvents.foraged(context.gameData(), context.payerId());
        return paid;
    }
}
