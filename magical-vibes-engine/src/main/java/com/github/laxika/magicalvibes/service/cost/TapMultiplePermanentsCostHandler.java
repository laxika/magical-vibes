package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.TapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.rules.CrewEvent;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Pays {@link TapMultiplePermanentsCost}: tap the cost's number of the payer's untapped permanents matching its filter
 * ("Tap five untapped Myr you control", "Tap X untapped Knights you control", "Tap another untapped creature you
 * control"), as one batch of taps. A station cost also reports each creature tapped as stationing the source.
 */
@Component
public class TapMultiplePermanentsCostHandler implements ChosenPermanentsCostHandler<TapMultiplePermanentsCost> {

    private final PermanentTapPaymentSupport support;
    private final GameQueryService gameQueryService;

    public TapMultiplePermanentsCostHandler(PermanentTapPaymentSupport support,
                                            @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<TapMultiplePermanentsCost> costType() {
        return TapMultiplePermanentsCost.class;
    }

    @Override
    public PermanentUse permanentUse() {
        return PermanentUse.TAPS;
    }

    @Override
    public int count(CostContext context, TapMultiplePermanentsCost cost, int xValue) {
        return support.count(context, cost.count(), xValue);
    }

    private Predicate<Permanent> fits(CostContext context, TapMultiplePermanentsCost cost) {
        return permanent -> support.matches(context.gameData(), permanent, cost.filter());
    }

    @Override
    public boolean canPay(CostContext context, TapMultiplePermanentsCost cost, int xValue) {
        return candidates(context, cost, xValue).permanentIds().size() >= count(context, cost, xValue);
    }

    @Override
    public CostObjects candidates(CostContext context, TapMultiplePermanentsCost cost, int xValue) {
        return CostObjects.permanents(support.candidateIds(context, fits(context, cost), cost.excludeSource()));
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, TapMultiplePermanentsCost cost, int xValue) {
        int count = count(context, cost, xValue);
        return Optional.of(CostQuestion.exactly(count, candidates(context, cost, xValue), cost.phrase(count),
                "to tap"));
    }

    @Override
    public Optional<GameText> check(CostContext context, TapMultiplePermanentsCost cost, int xValue, CostObjects objects) {
        int required = count(context, cost, xValue);
        if (objects.permanentIds().size() != required) {
            return Optional.of(GameText.plain("Must tap " + required + " permanents"
                    + PermanentTapPaymentSupport.forWhat(context)));
        }
        return support.check(context, objects.permanentIds(), fits(context, cost), cost.excludeSource(),
                "Permanent does not match the tap cost" + ofWhat(context));
    }

    @Override
    public Optional<GameText> checkNext(CostContext context, TapMultiplePermanentsCost cost, int xValue,
                                        List<UUID> chosenSoFar,
                                        Permanent chosen) {
        if (chosenSoFar.contains(chosen.getId())) {
            return Optional.of(GameText.plain("Permanent was already chosen for this cost"));
        }
        return support.checkOne(context, chosen.getId(), fits(context, cost), cost.excludeSource(),
                "Permanent does not match the required predicate");
    }

    @Override
    public PaidCost pay(CostContext context, TapMultiplePermanentsCost cost, int xValue, CostObjects objects) {
        GameData gameData = context.gameData();
        Permanent station = cost.station() && context.sourcePermanentId() != null
                ? gameQueryService.findPermanentById(gameData, context.sourcePermanentId()) : null;
        PermanentTapPaymentSupport.TapStep step = station == null ? PermanentTapPaymentSupport.TapStep.PLAIN
                : new PermanentTapPaymentSupport.TapStep() {
                    @Override
                    public void beforeBecameTapped(Permanent tapped) {
                        gameData.rulesEvents.occur(new CrewEvent.CreatureStations(station, tapped,
                                context.payerId()));
                    }
                };
        return support.tap(context, support.permanents(gameData, objects.permanentIds()), step);
    }

    @Override
    public String cannotPayMessage(CostContext context, TapMultiplePermanentsCost cost, int xValue) {
        return "Not enough untapped permanents to tap (need " + count(context, cost, xValue) + ", have "
                + candidates(context, cost, xValue).permanentIds().size() + ")";
    }

    @Override
    public String prompt(TapMultiplePermanentsCost cost, List<UUID> chosenSoFar, int remaining) {
        return cost.description() == null
                ? "Choose an untapped permanent to tap (" + remaining + " remaining)."
                : "Choose untapped " + cost.description() + " to tap (" + remaining + " remaining).";
    }

    private static String ofWhat(CostContext context) {
        return context.purpose() == CostPurpose.SPELL_CAST && context.source() != null
                ? " of " + context.source().getName() : "";
    }
}
