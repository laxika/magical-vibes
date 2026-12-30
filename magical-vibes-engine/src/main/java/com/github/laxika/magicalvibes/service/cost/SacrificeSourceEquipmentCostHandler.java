package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.SacrificeSourceEquipmentCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Pays {@link SacrificeSourceEquipmentCost}: the Equipment that granted the ability, the one permanent the activation
 * names for the cost ("{T}, Sacrifice Blazing Torch"), is sacrificed by the ability's controller, who must control it
 * and be allowed to sacrifice it for costs. It is sacrificed together with the activation's other cost sacrifices
 * ({@link PermanentSacrificePaymentSupport#together}).
 */
@Component
public class SacrificeSourceEquipmentCostHandler implements CostHandler<SacrificeSourceEquipmentCost> {

    private final PermanentSacrificePaymentSupport support;
    private final GameQueryService gameQueryService;

    public SacrificeSourceEquipmentCostHandler(PermanentSacrificePaymentSupport support,
                                               @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<SacrificeSourceEquipmentCost> costType() {
        return SacrificeSourceEquipmentCost.class;
    }

    @Override
    public boolean canPay(CostContext context, SacrificeSourceEquipmentCost cost, int xValue) {
        return !candidates(context, cost, xValue).permanentIds().isEmpty();
    }

    /** The permanents attached to the cost's source that its payer could sacrifice for it. */
    @Override
    public CostObjects candidates(CostContext context, SacrificeSourceEquipmentCost cost, int xValue) {
        UUID sourceId = context.sourcePermanentId();
        if (sourceId == null) {
            return CostObjects.NONE;
        }
        List<UUID> attached = new ArrayList<>();
        context.gameData().forEachPermanent((controllerId, permanent) -> {
            if (sourceId.equals(permanent.getAttachedTo()) && context.payerId().equals(controllerId)
                    && gameQueryService.canSacrificePermanentForCosts(context.gameData(), permanent)) {
                attached.add(permanent.getId());
            }
        });
        return CostObjects.permanents(attached);
    }

    @Override
    public CostObjects ownObjects(CostContext context, SacrificeSourceEquipmentCost cost) {
        return context.granter();
    }

    /** The granting permanent alone is judged, not every candidate. */
    @Override
    public Optional<GameText> cannotPay(CostContext context, SacrificeSourceEquipmentCost cost, int xValue) {
        return check(context, cost, xValue, ownObjects(context, cost));
    }

    /**
     * Checks that the one permanent named, the granting Equipment, is on the battlefield under the payer's control and
     * may be sacrificed for costs.
     */
    @Override
    public Optional<GameText> check(CostContext context, SacrificeSourceEquipmentCost cost, int xValue,
                                    CostObjects objects) {
        Permanent equipment = equipment(context, objects);
        if (equipment == null) {
            return Optional.of(GameText.plain("The granting Equipment is not on the battlefield"));
        }
        if (!context.payerId().equals(gameQueryService.findPermanentController(context.gameData(),
                equipment.getId()))) {
            return Optional.of(GameText.plain("You cannot sacrifice an Equipment you do not control"));
        }
        if (!gameQueryService.canSacrificePermanentForCosts(context.gameData(), equipment)) {
            return Optional.of(GameText.plain("Players can't sacrifice this Equipment to activate abilities"));
        }
        return Optional.empty();
    }

    @Override
    public List<UUID> sacrificed(CostContext context, SacrificeSourceEquipmentCost cost, CostObjects objects) {
        return objects.permanentIds();
    }

    @Override
    public PaidCost pay(CostContext context, SacrificeSourceEquipmentCost cost, int xValue, CostObjects objects) {
        Permanent equipment = equipment(context, objects);
        return equipment == null ? PaidCost.NOTHING : support.sacrifice(context, List.of(equipment));
    }

    private Permanent equipment(CostContext context, CostObjects objects) {
        return objects.permanentIds().size() != 1 ? null
                : gameQueryService.findPermanentById(context.gameData(), objects.permanentIds().getFirst());
    }
}
