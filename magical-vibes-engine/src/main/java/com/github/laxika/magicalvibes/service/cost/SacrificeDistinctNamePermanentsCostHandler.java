package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.SacrificeDistinctNamePermanentsCost;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Pays {@link SacrificeDistinctNamePermanentsCost}: N matching permanents with different names, sacrificed together. A
 * permanent with no name, such as a face-down one (CR 708.2), can't be one of them: objects have different names only
 * if each has a name (CR 201.2b). Chosen one at a time, a permanent is offered only while enough other names are left
 * to complete the payment.
 */
@Component
public class SacrificeDistinctNamePermanentsCostHandler
        implements SacrificeCostHandler<SacrificeDistinctNamePermanentsCost> {

    private final PermanentSacrificePaymentSupport support;
    private final GameQueryService gameQueryService;

    public SacrificeDistinctNamePermanentsCostHandler(PermanentSacrificePaymentSupport support,
                                                      @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<SacrificeDistinctNamePermanentsCost> costType() {
        return SacrificeDistinctNamePermanentsCost.class;
    }

    @Override
    public boolean canPay(CostContext context, SacrificeDistinctNamePermanentsCost cost, int xValue) {
        return matching(context, cost).stream().map(p -> nameOf(context.gameData(), p)).distinct().count()
                >= cost.count();
    }

    /** The named matching permanents the payer could sacrifice. */
    @Override
    public CostObjects candidates(CostContext context, SacrificeDistinctNamePermanentsCost cost, int xValue) {
        return CostObjects.permanents(matching(context, cost).stream().map(Permanent::getId).toList());
    }

    @Override
    public void validate(CostContext context, SacrificeDistinctNamePermanentsCost cost, int xValue,
                         CostObjects objects) {
        List<UUID> ids = objects.permanentIds();
        List<UUID> candidates = candidates(context, cost, xValue).permanentIds();
        Set<String> names = new HashSet<>();
        for (UUID id : ids) {
            Permanent permanent = gameQueryService.findPermanentById(context.gameData(), id);
            if (!candidates.contains(id) || permanent == null || !names.add(nameOf(context.gameData(), permanent))) {
                throw new IllegalStateException("Must sacrifice artifact tokens with different names");
            }
        }
        if (ids.size() != cost.count()) {
            throw new IllegalStateException("Must select exactly " + cost.count() + " permanents");
        }
    }

    @Override
    public PaidCost pay(CostContext context, SacrificeDistinctNamePermanentsCost cost, int xValue,
                        CostObjects objects) {
        return support.sacrifice(context, objects.permanentIds().stream()
                .map(id -> gameQueryService.findPermanentById(context.gameData(), id))
                .filter(Objects::nonNull)
                .toList());
    }

    @Override
    public int count(CostContext context, SacrificeDistinctNamePermanentsCost cost, int xValue) {
        return cost.count();
    }

    /** The matching permanents whose name no chosen one has, each leaving enough other names to finish. */
    @Override
    public List<UUID> choosableNext(CostContext context, SacrificeDistinctNamePermanentsCost cost, int xValue,
                                    List<UUID> chosenSoFar) {
        int remaining = cost.count() - chosenSoFar.size();
        if (remaining <= 0) {
            return List.of();
        }
        GameData gameData = context.gameData();
        List<Permanent> candidates = matching(context, cost);
        Set<String> chosenNames = chosenNames(context, chosenSoFar);
        return candidates.stream()
                .filter(permanent -> !chosenSoFar.contains(permanent.getId()))
                .filter(permanent -> !chosenNames.contains(nameOf(gameData, permanent)))
                .filter(permanent -> distinctNamesAfterChoice(gameData, candidates, permanent, chosenNames,
                        chosenSoFar) >= remaining - 1)
                .map(Permanent::getId)
                .toList();
    }

    @Override
    public void validateNext(CostContext context, SacrificeDistinctNamePermanentsCost cost, int xValue,
                             List<UUID> chosenSoFar, Permanent chosen) {
        if (!choosableNext(context, cost, xValue, chosenSoFar).contains(chosen.getId())) {
            throw new IllegalStateException("Must sacrifice artifact tokens with different names");
        }
    }

    /** Forced only when the permanents left to choose all have different names. */
    @Override
    public boolean forced(CostContext context, SacrificeDistinctNamePermanentsCost cost, int xValue,
                          List<UUID> chosenSoFar, int remaining) {
        List<UUID> valid = choosableNext(context, cost, xValue, chosenSoFar);
        Set<String> names = new HashSet<>();
        for (UUID id : valid) {
            Permanent permanent = gameQueryService.findPermanentById(context.gameData(), id);
            if (permanent != null) {
                names.add(nameOf(context.gameData(), permanent));
            }
        }
        return valid.size() <= remaining && names.size() == valid.size();
    }

    @Override
    public String cannotPayMessage(CostContext context, SacrificeDistinctNamePermanentsCost cost, int xValue) {
        return "Not enough permanents with different names to sacrifice (need " + cost.count() + ")";
    }

    @Override
    public String prompt(SacrificeDistinctNamePermanentsCost cost, List<UUID> chosenSoFar, int remaining) {
        return "Choose an artifact token with a different name to sacrifice (" + remaining + " remaining).";
    }

    private List<Permanent> matching(CostContext context, SacrificeDistinctNamePermanentsCost cost) {
        GameData gameData = context.gameData();
        return support.candidates(context, cost.filter(), false).stream()
                .filter(permanent -> nameOf(gameData, permanent) != null)
                .toList();
    }

    private Set<String> chosenNames(CostContext context, List<UUID> chosenSoFar) {
        Set<String> names = new HashSet<>();
        for (UUID id : chosenSoFar) {
            Permanent permanent = gameQueryService.findPermanentById(context.gameData(), id);
            if (permanent != null) {
                names.add(nameOf(context.gameData(), permanent));
            }
        }
        return names;
    }

    private int distinctNamesAfterChoice(GameData gameData, List<Permanent> candidates, Permanent chosen,
                                         Set<String> chosenNames, List<UUID> chosenSoFar) {
        String chosenName = nameOf(gameData, chosen);
        Set<String> names = new HashSet<>();
        for (Permanent candidate : candidates) {
            String name = nameOf(gameData, candidate);
            if (candidate != chosen && !chosenSoFar.contains(candidate.getId()) && !chosenNames.contains(name)
                    && !name.equals(chosenName)) {
                names.add(name);
            }
        }
        return names.size();
    }

    /**
     * {@code permanent}'s name as it is now (a name-changing effect applied), or null when it has none: face down
     * (CR 708.2), or a token copied from a face-down permanent.
     */
    private String nameOf(GameData gameData, Permanent permanent) {
        String name = gameQueryService.getEffectiveName(gameData, permanent);
        return name == null || name.isEmpty() ? null : name;
    }
}
