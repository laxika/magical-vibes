package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.UnattachSourceEquipmentCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Pays {@link UnattachSourceEquipmentCost}: "Unattach Shuriken", the Equipment that grants the equipped creature's
 * ability, or the source itself when it is the attached Equipment, becomes unattached
 * ({@link PermanentMovePaymentSupport#unattach}). The activation names that Equipment as the payment's one permanent.
 */
@Component
public class UnattachSourceEquipmentCostHandler implements CostHandler<UnattachSourceEquipmentCost> {

    private final PermanentMovePaymentSupport support;
    private final GameQueryService gameQueryService;

    public UnattachSourceEquipmentCostHandler(PermanentMovePaymentSupport support,
                                              @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<UnattachSourceEquipmentCost> costType() {
        return UnattachSourceEquipmentCost.class;
    }

    @Override
    public boolean canPay(CostContext context, UnattachSourceEquipmentCost cost, int xValue) {
        return !candidates(context, cost, xValue).permanentIds().isEmpty();
    }

    /** The source, when it is attached, and the permanents attached to it. */
    @Override
    public CostObjects candidates(CostContext context, UnattachSourceEquipmentCost cost, int xValue) {
        UUID sourceId = context.sourcePermanentId();
        if (sourceId == null) {
            return CostObjects.NONE;
        }
        List<UUID> attached = new ArrayList<>();
        context.gameData().forEachPermanent((controllerId, permanent) -> {
            if (sourceId.equals(permanent.getAttachedTo())
                    || (permanent.getId().equals(sourceId) && permanent.isAttached())) {
                attached.add(permanent.getId());
            }
        });
        return CostObjects.permanents(attached);
    }

    /** The permanent that granted the ability, or the source for an Equipment's own ability. */
    @Override
    public CostObjects ownObjects(CostContext context, UnattachSourceEquipmentCost cost) {
        CostObjects granter = context.granter();
        return !granter.isEmpty() || context.sourcePermanentId() == null ? granter
                : CostObjects.permanents(List.of(context.sourcePermanentId()));
    }

    /** The granting permanent alone is judged, not every candidate. */
    @Override
    public Optional<GameText> cannotPay(CostContext context, UnattachSourceEquipmentCost cost, int xValue) {
        return check(context, cost, xValue, ownObjects(context, cost));
    }

    /** Checks that the one permanent named, the Equipment to unattach, is on the battlefield and attached. */
    @Override
    public Optional<GameText> check(CostContext context, UnattachSourceEquipmentCost cost, int xValue, CostObjects objects) {
        Permanent equipment = equipment(context, objects);
        if (equipment == null || !equipment.isAttached()) {
            return Optional.of(GameText.plain("The granting Equipment is not attached"));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, UnattachSourceEquipmentCost cost, int xValue, CostObjects objects) {
        Permanent equipment = equipment(context, objects);
        return equipment == null ? PaidCost.NOTHING : support.unattach(context, equipment, false);
    }

    private Permanent equipment(CostContext context, CostObjects objects) {
        return objects.permanentIds().size() != 1 ? null
                : gameQueryService.findPermanentById(context.gameData(), objects.permanentIds().getFirst());
    }
}
