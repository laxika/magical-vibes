package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsSequenceCost;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Pays {@link SacrificePermanentsSequenceCost}: one distinct permanent for each of its filters, in order (Angel's
 * Herald's "a green creature, a white creature, and a blue creature"), sacrificed together. The n-th permanent chosen
 * pays the n-th filter, and a permanent is offered for a filter only while the filters after it can each still be paid
 * by a different permanent (a system of distinct representatives). Filters are judged from the ability's source, so a
 * filter may name the source itself ("…, and this creature").
 */
@Component
public class SacrificePermanentsSequenceCostHandler implements SacrificeCostHandler<SacrificePermanentsSequenceCost> {

    private final PermanentSacrificePaymentSupport support;
    private final GameQueryService gameQueryService;

    public SacrificePermanentsSequenceCostHandler(PermanentSacrificePaymentSupport support,
                                                  @Lazy GameQueryService gameQueryService) {
        this.support = support;
        this.gameQueryService = gameQueryService;
    }

    @Override
    public Class<SacrificePermanentsSequenceCost> costType() {
        return SacrificePermanentsSequenceCost.class;
    }

    @Override
    public boolean canPay(CostContext context, SacrificePermanentsSequenceCost cost, int xValue) {
        return canMatch(context, cost.filters(), available(context, List.of()));
    }

    /** The permanents that could pay one of the filters. */
    @Override
    public CostObjects candidates(CostContext context, SacrificePermanentsSequenceCost cost, int xValue) {
        return CostObjects.permanents(available(context, List.of()).stream()
                .filter(permanent -> cost.filters().stream().anyMatch(filter -> matches(context, permanent, filter)))
                .map(Permanent::getId)
                .toList());
    }

    @Override
    public Optional<GameText> check(CostContext context, SacrificePermanentsSequenceCost cost, int xValue,
                                    CostObjects objects) {
        List<UUID> ids = objects.permanentIds();
        if (ids.size() != cost.filters().size() || new HashSet<>(ids).size() != ids.size()) {
            return Optional.of(GameText.plain("Must select exactly " + cost.filters().size() + " permanents"));
        }
        for (int slot = 0; slot < ids.size(); slot++) {
            Permanent permanent = gameQueryService.findPermanentById(context.gameData(), ids.get(slot));
            if (permanent == null || !available(context, List.of()).contains(permanent)
                    || !matches(context, permanent, cost.filters().get(slot))) {
                return Optional.of(GameText.plain("Must sacrifice a permanent matching: "
                        + cost.descriptions().get(slot)));
            }
        }
        return Optional.empty();
    }

    @Override
    public PaidCost pay(CostContext context, SacrificePermanentsSequenceCost cost, int xValue, CostObjects objects) {
        return support.sacrifice(context, objects.permanentIds().stream()
                .map(id -> gameQueryService.findPermanentById(context.gameData(), id))
                .filter(Objects::nonNull)
                .toList());
    }

    @Override
    public int count(CostContext context, SacrificePermanentsSequenceCost cost, int xValue) {
        return cost.filters().size();
    }

    /** The permanents that pay the next filter and leave the later filters payable. */
    @Override
    public List<UUID> choosableNext(CostContext context, SacrificePermanentsSequenceCost cost, int xValue,
                                    List<UUID> chosenSoFar) {
        int slot = chosenSoFar.size();
        if (slot >= cost.filters().size()) {
            return List.of();
        }
        List<Permanent> available = available(context, chosenSoFar);
        PermanentPredicate filter = cost.filters().get(slot);
        List<PermanentPredicate> laterSlots = cost.filters().subList(slot + 1, cost.filters().size());
        return available.stream()
                .filter(permanent -> matches(context, permanent, filter))
                .filter(permanent -> canMatch(context, laterSlots,
                        available.stream().filter(other -> other != permanent).toList()))
                .map(Permanent::getId)
                .toList();
    }

    @Override
    public Optional<GameText> checkNext(CostContext context, SacrificePermanentsSequenceCost cost, int xValue,
                                        List<UUID> chosenSoFar, Permanent chosen) {
        int slot = chosenSoFar.size();
        if (slot >= cost.filters().size()) {
            return Optional.of(GameText.plain("No sacrifice slots remaining"));
        }
        if (!choosableNext(context, cost, xValue, chosenSoFar).contains(chosen.getId())) {
            return Optional.of(GameText.plain("Must sacrifice a permanent matching: " + cost.descriptions().get(slot)));
        }
        return Optional.empty();
    }

    /**
     * Only the last pick is ever made unasked: the permanents chosen unasked are all chosen at once, which pays the
     * filters left only when one filter with one choice is left.
     */
    @Override
    public boolean forced(CostContext context, SacrificePermanentsSequenceCost cost, int xValue,
                          List<UUID> chosenSoFar, int remaining) {
        return remaining <= 1
                && choosableNext(context, cost, xValue, chosenSoFar).size() <= 1;
    }

    /** Each pick keeps the later filters payable, so one pick left to offer means the rest can be paid. */
    @Override
    public boolean canFinish(CostContext context, SacrificePermanentsSequenceCost cost, int xValue,
                             List<UUID> chosenSoFar, int remaining) {
        return remaining <= 0 || !choosableNext(context, cost, xValue, chosenSoFar).isEmpty();
    }

    @Override
    public String cannotPayMessage(CostContext context, SacrificePermanentsSequenceCost cost, int xValue) {
        return "Not enough permanents to sacrifice for: " + String.join(", ", cost.descriptions());
    }

    @Override
    public String prompt(SacrificePermanentsSequenceCost cost, List<UUID> chosenSoFar, int remaining) {
        int slot = chosenSoFar.size();
        String label = slot < cost.descriptions().size() ? cost.descriptions().get(slot) : "permanent";
        return "Choose a permanent to sacrifice (" + label + ").";
    }

    /** The payer's permanents not yet chosen that they could sacrifice for a cost. */
    private List<Permanent> available(CostContext context, List<UUID> chosenSoFar) {
        GameData gameData = context.gameData();
        return gameData.playerBattlefields.getOrDefault(context.payerId(), List.of()).stream()
                .filter(permanent -> !chosenSoFar.contains(permanent.getId()))
                .filter(permanent -> gameQueryService.canSacrificePermanentForCosts(gameData, permanent))
                .toList();
    }

    private boolean matches(CostContext context, Permanent permanent, PermanentPredicate filter) {
        GameData gameData = context.gameData();
        return support.matches(context, permanent, filter)
                && !context.taken().contains(permanent.getId())
                && gameQueryService.canChooseToSacrificeForCosts(gameData, permanent, filter);
    }

    /** Whether every filter of {@code slots} can be paid by a different permanent of {@code permanents}. */
    private boolean canMatch(CostContext context, List<PermanentPredicate> slots, List<Permanent> permanents) {
        return PermanentMatching.eachHasItsOwn(slots.stream()
                .map(filter -> permanents.stream().filter(permanent -> matches(context, permanent, filter))
                        .map(Permanent::getId).toList())
                .toList());
    }
}
