package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.CasualtyCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Pays {@link CasualtyCost}: "you may sacrifice a creature with power N or greater" (CR 702.153a), N the announced X
 * for casualty X ({@link CasualtyCost#powerAtLeastChosenX}). Choosing no creature pays nothing; the one chosen is
 * sacrificed ({@link PermanentSacrificePaymentSupport#sacrifice}).
 */
@Component
public class CasualtyCostHandler implements CostHandler<CasualtyCost> {

    private final PermanentSacrificePaymentSupport support;
    private final GameQueryService gameQueryService;

    public CasualtyCostHandler(PermanentSacrificePaymentSupport support, @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<CasualtyCost> costType() {
        return CasualtyCost.class;
    }

    /** Always: the cost is optional. */
    @Override
    public boolean canPay(CostContext context, CasualtyCost cost, int xValue) {
        return true;
    }

    /** The creatures with enough power the payer could sacrifice. */
    @Override
    public CostObjects candidates(CostContext context, CasualtyCost cost, int xValue) {
        return CostObjects.permanents(support.candidates(context, null, false).stream()
                .filter(permanent -> qualifies(context.gameData(), cost, xValue, permanent))
                .map(Permanent::getId)
                .toList());
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, CasualtyCost cost, int xValue) {
        return Optional.of(CostQuestion.between(0, 1, candidates(context, cost, xValue), description(cost, xValue),
                "to sacrifice for casualty"));
    }

    /**
     * Checks the creature a spell names for its casualty, if any, with the messages a caster reads
     * ({@link PermanentSacrificePaymentSupport#checkChosenForSpell}).
     */
    @Override
    public Optional<GameText> check(CostContext context, CasualtyCost cost, int xValue, CostObjects objects) {
        List<UUID> ids = objects.permanentIds();
        if (ids.isEmpty()) {
            return Optional.empty();
        }
        if (ids.size() > 1) {
            return Optional.of(GameText.plain("Casualty sacrifices one creature"));
        }
        GameData gameData = context.gameData();
        String spell = context.source() == null ? "this spell" : context.source().getName();
        if (!gameQueryService.canSacrificeCreaturesForCosts(gameData)) {
            return Optional.of(GameText.plain("Players can't sacrifice creatures to cast " + spell));
        }
        return PermanentSacrificePaymentSupport.checkChosenForSpell(gameData, gameQueryService, context.payer(),
                context.source(), ids.getFirst(), description(cost, xValue),
                permanent -> qualifies(gameData, cost, xValue, permanent));
    }

    @Override
    public List<UUID> sacrificed(CostContext context, CasualtyCost cost, CostObjects objects) {
        return objects.permanentIds();
    }

    @Override
    public PaidCost pay(CostContext context, CasualtyCost cost, int xValue, CostObjects objects) {
        return support.sacrifice(context, objects.permanentIds().stream()
                .map(id -> gameQueryService.findPermanentById(context.gameData(), id))
                .filter(Objects::nonNull)
                .toList());
    }

    /** "a creature with power N or greater". */
    public static String description(CasualtyCost cost, int xValue) {
        return "a creature with power " + (cost.powerAtLeastChosenX() ? xValue : cost.minimumPower()) + " or greater";
    }

    private boolean qualifies(GameData gameData, CasualtyCost cost, int xValue, Permanent permanent) {
        int required = cost.powerAtLeastChosenX() ? xValue : cost.minimumPower();
        return gameQueryService.isCreature(gameData, permanent)
                && gameQueryService.getEffectivePower(gameData, permanent) >= required;
    }
}
