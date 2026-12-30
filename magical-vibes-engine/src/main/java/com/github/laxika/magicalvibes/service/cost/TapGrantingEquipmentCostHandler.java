package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.TapGrantingEquipmentCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Pays {@link TapGrantingEquipmentCost}: the equipped creature's granted ability taps the Equipment that grants it
 * (Fishing Pole). The caller names that Equipment, the one permanent paid with; the candidates are the untapped
 * permanents attached to the ability's source.
 */
@Component
public class TapGrantingEquipmentCostHandler implements CostHandler<TapGrantingEquipmentCost> {

    private final PermanentTapPaymentSupport support;
    private final GameQueryService gameQueryService;

    public TapGrantingEquipmentCostHandler(PermanentTapPaymentSupport support,
                                           @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<TapGrantingEquipmentCost> costType() {
        return TapGrantingEquipmentCost.class;
    }

    @Override
    public boolean canPay(CostContext context, TapGrantingEquipmentCost cost, int xValue) {
        return !candidates(context, cost, xValue).permanentIds().isEmpty();
    }

    @Override
    public CostObjects candidates(CostContext context, TapGrantingEquipmentCost cost, int xValue) {
        UUID sourceId = context.sourcePermanentId();
        if (sourceId == null) {
            return CostObjects.NONE;
        }
        List<UUID> attached = new ArrayList<>();
        context.gameData().forEachPermanent((controllerId, permanent) -> {
            if (sourceId.equals(permanent.getAttachedTo()) && !permanent.isTapped()) {
                attached.add(permanent.getId());
            }
        });
        return CostObjects.permanents(attached);
    }

    @Override
    public CostObjects ownObjects(CostContext context, TapGrantingEquipmentCost cost) {
        return context.granter();
    }

    /** The granting permanent alone is judged, not every candidate. */
    @Override
    public Optional<GameText> cannotPay(CostContext context, TapGrantingEquipmentCost cost, int xValue) {
        return check(context, cost, xValue, ownObjects(context, cost));
    }

    /**
     * Checks that the one permanent named is the granting Equipment, on the battlefield and untapped.
     *
     * @throws IllegalStateException naming what is wrong
     */
    @Override
    public Optional<GameText> check(CostContext context, TapGrantingEquipmentCost cost, int xValue, CostObjects objects) {
        GameData gameData = context.gameData();
        Permanent equipment = objects.permanentIds().size() != 1 ? null
                : gameQueryService.findPermanentById(gameData, objects.permanentIds().getFirst());
        if (equipment == null) {
            return Optional.of(GameText.plain("The granting Equipment is not on the battlefield"));
        }
        if (equipment.isTapped()) {
            return Optional.of(GameText.plain("The granting Equipment is already tapped"));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, TapGrantingEquipmentCost cost, int xValue, CostObjects objects) {
        return support.tap(context, support.permanents(context.gameData(), objects.permanentIds()),
                PermanentTapPaymentSupport.TapStep.PLAIN);
    }
}
