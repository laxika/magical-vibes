package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Pays {@link SacrificeSelfCost}: the cost's source permanent ({@link CostContext#sourcePermanentId}), while it is
 * still that object on the battlefield under the payer's control (CR 400.7) and could be sacrificed, is sacrificed
 * ({@link PermanentSacrificePaymentSupport#sacrifice}). Its power, read before it leaves (CR 608.2h), may be the X:
 * at least 0, or as it is for a signed X. An activation sacrifices its source with the other permanents its costs
 * chose, in one batch, and names the source in its own line.
 */
@Component
public class SacrificeSelfCostHandler implements CostHandler<SacrificeSelfCost> {

    private final PermanentSacrificePaymentSupport support;
    private final GameQueryService gameQueryService;

    public SacrificeSelfCostHandler(PermanentSacrificePaymentSupport support, @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<SacrificeSelfCost> costType() {
        return SacrificeSelfCost.class;
    }

    @Override
    public boolean canPay(CostContext context, SacrificeSelfCost cost, int xValue) {
        return source(context) != null;
    }

    @Override
    public CostObjects candidates(CostContext context, SacrificeSelfCost cost, int xValue) {
        Permanent source = source(context);
        return source == null ? CostObjects.NONE : CostObjects.permanents(List.of(source.getId()));
    }

    @Override
    public Optional<GameText> cannotPay(CostContext context, SacrificeSelfCost cost, int xValue) {
        Permanent source = context.sourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
        if (source != null && !gameQueryService.canSacrificePermanentForCosts(context.gameData(), source)) {
            return Optional.of(GameText.plain("Players can't sacrifice this permanent to activate abilities"));
        }
        return check(context, cost, xValue, CostObjects.NONE);
    }

    @Override
    public List<UUID> sacrificed(CostContext context, SacrificeSelfCost cost, CostObjects objects) {
        return candidates(context, cost, 0).permanentIds();
    }

    @Override
    public Optional<GameText> check(CostContext context, SacrificeSelfCost cost, int xValue, CostObjects objects) {
        Permanent source = source(context);
        if (source == null) {
            return Optional.of(GameText.plain("This permanent can't be sacrificed"));
        }
        if (!objects.permanentIds().isEmpty() && !objects.permanentIds().equals(List.of(source.getId()))) {
            return Optional.of(GameText.plain("Only this permanent pays its sacrifice cost"));
        }
        return Optional.empty();
    }

    /** Sacrifices the source; ignores {@code objects}. */
    @Override
    public PaidCost pay(CostContext context, SacrificeSelfCost cost, int xValue, CostObjects objects) {
        Permanent source = source(context);
        if (source == null) {
            return PaidCost.NOTHING;
        }
        Integer x = xValueOf(context, cost, source);
        // An activated ability's source is named by the activation's own line, not logged as a sacrifice.
        return support.sacrifice(context, List.of(source),
                context.purpose() == CostPurpose.ACTIVATION ? Set.of(source.getId()) : Set.of()).withXValue(x);
    }

    /** The source's power as the X, as it is now, or {@code null} when the cost tracks none. */
    public Integer xValueOf(CostContext context, SacrificeSelfCost cost, Permanent source) {
        if (!cost.trackPower()) {
            return null;
        }
        int power = gameQueryService.getEffectivePower(context.gameData(), source);
        return cost.signedPower() ? power : Math.max(0, power);
    }

    private Permanent source(CostContext context) {
        GameData gameData = context.gameData();
        if (context.sourcePermanentId() == null) {
            return null;
        }
        Permanent source = gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
        if (source == null || !context.payerId().equals(
                gameQueryService.findPermanentController(gameData, source.getId()))) {
            return null;
        }
        boolean sacrificable = context.purpose() == CostPurpose.RESOLUTION
                ? !gameQueryService.cantBeSacrificedByResolvingEffect(gameData, source)
                        && !gameQueryService.isProtectedFromSacrificeBy(gameData, source, context.entry())
                : gameQueryService.canSacrificePermanentForCosts(gameData, source);
        return sacrificable ? source : null;
    }
}
