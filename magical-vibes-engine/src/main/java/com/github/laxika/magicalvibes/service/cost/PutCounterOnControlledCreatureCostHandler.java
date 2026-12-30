package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.PutCounterOnControlledCreatureCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Pays {@link PutCounterOnControlledCreatureCost}: put the counters on a creature the payer controls (Scarscale Ritual's
 * "put a -1/-1 counter on a creature you control", "blight N", "blight X" with the announced X). A creature that can't
 * get the counters can't be chosen (CR 118.3, 701.68b). The payment's permanent is the creature that got them.
 */
@Component
public class PutCounterOnControlledCreatureCostHandler
        implements ChosenPermanentsCostHandler<PutCounterOnControlledCreatureCost> {

    private final CounterPaymentSupport support;
    private final GameQueryService gameQueryService;
    private final AmountEvaluationService amountEvaluationService;

    public PutCounterOnControlledCreatureCostHandler(CounterPaymentSupport support,
                                                     @Lazy GameQueryService gameQueryService,
                                                     @Lazy AmountEvaluationService amountEvaluationService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
        this.amountEvaluationService = amountEvaluationService;
    }

    @Override
    public Class<PutCounterOnControlledCreatureCost> costType() {
        return PutCounterOnControlledCreatureCost.class;
    }

    @Override
    public PermanentUse permanentUse() {
        return PermanentUse.KEEPS;
    }

    /** How many counters the cost puts, with the X {@code xValue}. */
    public int amount(CostContext context, PutCounterOnControlledCreatureCost cost, int xValue) {
        if (cost.amount() instanceof Fixed fixed) {
            return fixed.value();
        }
        return amountEvaluationService.evaluate(context.gameData(), cost.amount(),
                new AmountContext(context.payerId(), null, null, xValue, 0));
    }

    @Override
    public int count(CostContext context, PutCounterOnControlledCreatureCost cost, int xValue) {
        return 1;
    }

    private boolean fits(CostContext context, PutCounterOnControlledCreatureCost cost, int xValue,
                         Permanent permanent) {
        GameData gameData = context.gameData();
        return gameQueryService.isCreature(gameData, permanent)
                && !gameQueryService.cantBeChosen(gameData, permanent)
                && (amount(context, cost, xValue) <= 0 || support.canGet(gameData, permanent, cost.counterType()));
    }

    @Override
    public boolean canPay(CostContext context, PutCounterOnControlledCreatureCost cost, int xValue) {
        return xValue >= 0 && !candidates(context, cost, xValue).permanentIds().isEmpty();
    }

    @Override
    public CostObjects candidates(CostContext context, PutCounterOnControlledCreatureCost cost, int xValue) {
        return CostObjects.permanents(context.gameData().playerBattlefields
                .getOrDefault(context.payerId(), List.of()).stream()
                .filter(permanent -> fits(context, cost, xValue, permanent))
                .map(Permanent::getId)
                .toList());
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, PutCounterOnControlledCreatureCost cost, int xValue) {
        return Optional.of(CostQuestion.between(cost.optional() ? 0 : 1, 1, candidates(context, cost, xValue),
                "a creature you control", "to put the counters on"));
    }

    /** "Blight X" bounds no X itself: the spell does ({@code Card.getXValueCap}). */
    @Override
    public Optional<XBounds> xBounds(CostContext context, PutCounterOnControlledCreatureCost cost, CostObjects free) {
        return cost.amount() instanceof XValue ? Optional.of(new XBounds(0, Integer.MAX_VALUE)) : Optional.empty();
    }

    @Override
    public Optional<GameText> check(CostContext context, PutCounterOnControlledCreatureCost cost, int xValue,
                                    CostObjects objects) {
        if (xValue < 0) {
            return Optional.of(GameText.plain("X can't be negative"));
        }
        if (objects.permanentIds().size() != 1) {
            return Optional.of(GameText.plain("Must put the counters on a creature you control"
                    + PermanentTapPaymentSupport.forWhat(context)));
        }
        GameData gameData = context.gameData();
        UUID creatureId = objects.permanentIds().getFirst();
        Permanent creature = creatureId == null ? null : gameQueryService.findPermanentById(gameData, creatureId);
        if (creature == null) {
            return Optional.of(GameText.plain("Counter target not found on battlefield"));
        }
        if (!context.payerId().equals(gameQueryService.findPermanentController(gameData, creatureId))) {
            return Optional.of(GameText.plain("Can only put a counter on a creature you control"));
        }
        return checkCreature(context, cost, xValue, creature);
    }

    private Optional<GameText> checkCreature(CostContext context, PutCounterOnControlledCreatureCost cost, int xValue,
                                             Permanent chosen) {
        GameData gameData = context.gameData();
        if (!gameQueryService.isCreature(gameData, chosen)) {
            return Optional.of(GameText.plain("Counter target must be a creature"));
        }
        if (amount(context, cost, xValue) > 0 && !support.canGet(gameData, chosen, cost.counterType())) {
            return Optional.of(GameText.plain("The chosen creature can't have "
                    + CounterPaymentSupport.label(cost.counterType()) + " counters put on it"));
        }
        if (gameQueryService.cantBeChosen(gameData, chosen)) {
            return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, chosen), " can't be chosen"));
        }
        return Optional.empty();
    }

    @Override
    public Optional<GameText> checkNext(CostContext context, PutCounterOnControlledCreatureCost cost, int xValue,
                                        List<UUID> chosenSoFar, Permanent chosen) {
        if (!context.gameData().playerBattlefields.getOrDefault(context.payerId(), List.of()).contains(chosen)) {
            return Optional.of(GameText.plain("Can only put a counter on a creature you control"));
        }
        return checkCreature(context, cost, xValue, chosen);
    }

    @Override
    public List<ChoiceContext.PlannedCounters> countersPut(CostContext context, PutCounterOnControlledCreatureCost cost, int xValue,
                                                           CostObjects objects) {
        return objects.permanentIds().isEmpty() ? List.of() : support.placement(context,
                gameQueryService.findPermanentById(context.gameData(), objects.permanentIds().getFirst()),
                cost.counterType(), amount(context, cost, xValue));
    }

    @Override
    public PaidCost pay(CostContext context, PutCounterOnControlledCreatureCost cost, int xValue,
                        CostObjects objects) {
        support.put(context, countersPut(context, cost, xValue, objects));
        return new PaidCost(List.of(), objects.permanentIds(), null);
    }

    @Override
    public String cannotPayMessage(CostContext context, PutCounterOnControlledCreatureCost cost, int xValue) {
        return xValue < 0 ? "X can't be negative"
                : "No creature you control to put " + CounterPaymentSupport.counterWords(1, cost.counterType())
                + " on";
    }

    @Override
    public String prompt(PutCounterOnControlledCreatureCost cost, List<UUID> chosenSoFar, int remaining) {
        return "Choose a creature to put " + CounterPaymentSupport.counterWords(1, cost.counterType()) + " on.";
    }
}
