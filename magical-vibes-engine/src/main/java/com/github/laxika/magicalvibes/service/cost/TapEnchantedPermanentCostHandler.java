package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.TapEnchantedPermanentCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.GameActionException;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Pays {@link TapEnchantedPermanentCost}: an Aura's ability taps the permanent the Aura enchants (Earthlore), whoever
 * controls it; the Aura itself is not tapped. There is nothing to choose, so it ignores the objects it is given.
 */
@Component
public class TapEnchantedPermanentCostHandler implements CostHandler<TapEnchantedPermanentCost> {

    private final PermanentTapPaymentSupport support;
    private final GameQueryService gameQueryService;

    public TapEnchantedPermanentCostHandler(PermanentTapPaymentSupport support,
                                            @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<TapEnchantedPermanentCost> costType() {
        return TapEnchantedPermanentCost.class;
    }

    /** The permanent the cost's source Aura is attached to, or {@code null}. */
    private Permanent enchanted(CostContext context) {
        GameData gameData = context.gameData();
        Permanent aura = context.sourcePermanentId() == null ? null
                : gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
        return aura == null || !aura.isAttached() ? null : gameQueryService.findPermanentById(gameData,
                aura.getAttachedTo());
    }

    @Override
    public boolean canPay(CostContext context, TapEnchantedPermanentCost cost, int xValue) {
        Permanent enchanted = enchanted(context);
        return enchanted != null && !enchanted.isTapped();
    }

    @Override
    public CostObjects candidates(CostContext context, TapEnchantedPermanentCost cost, int xValue) {
        return canPay(context, cost, xValue) ? CostObjects.permanents(List.of(enchanted(context).getId()))
                : CostObjects.NONE;
    }

    /**
     * Checks that the source Aura enchants an untapped permanent.
     *
     * @throws GameActionException naming the Aura that enchants nothing or the permanent already tapped
     */
    @Override
    public Optional<GameText> check(CostContext context, TapEnchantedPermanentCost cost, int xValue, CostObjects objects) {
        GameData gameData = context.gameData();
        Permanent enchanted = enchanted(context);
        if (enchanted == null) {
            Permanent aura = context.sourcePermanentId() == null ? null
                    : gameQueryService.findPermanentById(gameData, context.sourcePermanentId());
            throw aura == null ? new IllegalStateException("The Aura is not on the battlefield")
                    : new GameActionException(GameText.of(FaceDownVisibility.ref(gameData, aura),
                    " is not attached to a permanent"));
        }
        if (enchanted.isTapped()) {
            return Optional.of(GameText.of(FaceDownVisibility.ref(gameData, enchanted),
                    " is already tapped"));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, TapEnchantedPermanentCost cost, int xValue, CostObjects objects) {
        Permanent enchanted = enchanted(context);
        return enchanted == null ? PaidCost.NOTHING
                : support.tap(context, List.of(enchanted), PermanentTapPaymentSupport.TapStep.PLAIN);
    }
}
