package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.UnattachEquipmentFromSourceCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Pays {@link UnattachEquipmentFromSourceCost}: unattach an Equipment attached to the ability's source, whoever
 * controls it (Captain America, First Avenger: "Unattach an Equipment from Captain America"), through
 * {@link PermanentMovePaymentSupport#unattach}. Its mana value is the X.
 */
@Component
public class UnattachEquipmentFromSourceCostHandler
        implements ChosenPermanentsCostHandler<UnattachEquipmentFromSourceCost> {

    private final PermanentMovePaymentSupport support;
    private final GameQueryService gameQueryService;

    public UnattachEquipmentFromSourceCostHandler(PermanentMovePaymentSupport support,
                                                  @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<UnattachEquipmentFromSourceCost> costType() {
        return UnattachEquipmentFromSourceCost.class;
    }

    @Override
    public PermanentUse permanentUse() {
        return PermanentUse.KEEPS;
    }

    @Override
    public boolean anyController(UnattachEquipmentFromSourceCost cost) {
        return true;
    }

    @Override
    public int count(CostContext context, UnattachEquipmentFromSourceCost cost, int xValue) {
        return 1;
    }

    @Override
    public boolean canPay(CostContext context, UnattachEquipmentFromSourceCost cost, int xValue) {
        return !candidates(context, cost, xValue).permanentIds().isEmpty();
    }

    /** The Equipment attached to the source that can be chosen, in turn order. */
    @Override
    public CostObjects candidates(CostContext context, UnattachEquipmentFromSourceCost cost, int xValue) {
        GameData gameData = context.gameData();
        UUID sourceId = context.sourcePermanentId();
        if (sourceId == null || gameQueryService.findPermanentById(gameData, sourceId) == null) {
            return CostObjects.NONE;
        }
        List<UUID> attached = new ArrayList<>();
        gameData.forEachPermanent((controllerId, permanent) -> {
            if (attachedEquipment(context, permanent)) {
                attached.add(permanent.getId());
            }
        });
        return CostObjects.permanents(attached);
    }

    private boolean attachedEquipment(CostContext context, Permanent permanent) {
        return context.sourcePermanentId().equals(permanent.getAttachedTo())
                && gameQueryService.hasEffectiveSubtype(context.gameData(), permanent, CardSubtype.EQUIPMENT)
                && !gameQueryService.cantBeChosen(context.gameData(), permanent);
    }

    @Override
    public Optional<GameText> check(CostContext context, UnattachEquipmentFromSourceCost cost, int xValue,
                                    CostObjects objects) {
        if (objects.permanentIds().size() != 1
                || !candidates(context, cost, xValue).permanentIds().contains(objects.permanentIds().getFirst())) {
            return Optional.of(GameText.plain("Choose an Equipment attached to the source"));
        }
        return Optional.empty();
    }

    @Override
    public Optional<GameText> checkNext(CostContext context, UnattachEquipmentFromSourceCost cost, int xValue,
                                        List<UUID> chosenSoFar, Permanent chosen) {
        if (chosenSoFar.contains(chosen.getId())
                || !candidates(context, cost, xValue).permanentIds().contains(chosen.getId())) {
            return Optional.of(GameText.plain("Choose an Equipment attached to the source"));
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, UnattachEquipmentFromSourceCost cost, int xValue, CostObjects objects) {
        List<Permanent> equipment = support.permanents(context.gameData(), objects.permanentIds());
        return equipment.isEmpty() ? PaidCost.NOTHING : support.unattach(context, equipment.getFirst(), true);
    }

    @Override
    public String cannotPayMessage(CostContext context, UnattachEquipmentFromSourceCost cost, int xValue) {
        return "No Equipment is attached to the source";
    }

    @Override
    public String prompt(UnattachEquipmentFromSourceCost cost, List<UUID> chosenSoFar, int remaining) {
        return "Choose an Equipment attached to the source.";
    }
}
