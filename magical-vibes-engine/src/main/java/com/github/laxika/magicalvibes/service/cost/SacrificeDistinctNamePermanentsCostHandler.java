package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CardNames;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.SacrificeDistinctNamePermanentsCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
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
        return CardNames.mostDifferent(matching(context, cost).stream()
                .map(permanent -> namesOf(context, permanent)).toList()) >= cost.count();
    }

    /** The named matching permanents the payer could sacrifice. */
    @Override
    public CostObjects candidates(CostContext context, SacrificeDistinctNamePermanentsCost cost, int xValue) {
        return CostObjects.permanents(matching(context, cost).stream().map(Permanent::getId).toList());
    }

    @Override
    public Optional<GameText> check(CostContext context, SacrificeDistinctNamePermanentsCost cost, int xValue,
                                    CostObjects objects) {
        List<UUID> ids = objects.permanentIds();
        List<UUID> candidates = candidates(context, cost, xValue).permanentIds();
        if (!candidates.containsAll(ids) || !CardNames.allDifferent(namesOf(context, ids))) {
            return Optional.of(GameText.plain("Must sacrifice artifact tokens with different names"));
        }
        if (ids.size() != cost.count()) {
            return Optional.of(GameText.plain("Must select exactly " + cost.count() + " permanents"));
        }
        return Optional.empty();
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
        List<List<String>> chosenNames = namesOf(context, chosenSoFar);
        List<Permanent> candidates = matching(context, cost).stream()
                .filter(permanent -> differsFrom(namesOf(context, permanent), chosenNames)).toList();
        return candidates.stream()
                .filter(permanent -> CardNames.mostDifferent(candidates.stream()
                        .map(other -> namesOf(context, other))
                        .filter(names -> differsFrom(names, List.of(namesOf(context, permanent)))).toList())
                        >= remaining - 1)
                .map(Permanent::getId)
                .toList();
    }

    @Override
    public Optional<GameText> checkNext(CostContext context, SacrificeDistinctNamePermanentsCost cost, int xValue,
                                        List<UUID> chosenSoFar, Permanent chosen) {
        if (!choosableNext(context, cost, xValue, chosenSoFar).contains(chosen.getId())) {
            return Optional.of(GameText.plain("Must sacrifice artifact tokens with different names"));
        }
        return Optional.empty();
    }

    /** Forced only when the permanents left to choose all have different names. */
    @Override
    public boolean forced(CostContext context, SacrificeDistinctNamePermanentsCost cost, int xValue,
                          List<UUID> chosenSoFar, int remaining) {
        List<UUID> valid = choosableNext(context, cost, xValue, chosenSoFar);
        return valid.size() <= remaining && CardNames.allDifferent(namesOf(context, valid));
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
        return support.candidates(context, cost.filter(), false).stream()
                .filter(permanent -> !namesOf(context, permanent).isEmpty())
                .toList();
    }

    /** Whether an object with {@code names} has a different name than each of {@code others} (CR 201.2c). */
    private static boolean differsFrom(List<String> names, List<List<String>> others) {
        return others.stream().noneMatch(other -> CardNames.share(names, other));
    }

    /** The names of each of the permanents {@code ids} still on the battlefield. */
    private List<List<String>> namesOf(CostContext context, List<UUID> ids) {
        return ids.stream().map(id -> gameQueryService.findPermanentById(context.gameData(), id))
                .filter(Objects::nonNull).map(permanent -> namesOf(context, permanent)).toList();
    }

    /**
     * {@code permanent}'s names as it is now (a name-changing effect applied); none when it is face down (CR 708.2), or
     * a token copied from a face-down permanent.
     */
    private List<String> namesOf(CostContext context, Permanent permanent) {
        return gameQueryService.namesOf(context.gameData(), permanent);
    }
}
