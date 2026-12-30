package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.UntapMultiplePermanentsCost;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.TapUntapSupport;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Pays {@link UntapMultiplePermanentsCost}: untap the cost's number of tapped permanents matching its filter, the
 * payer's own (Crackleburr) or, for an opponent-controlled cost, an opponent's (Benthic Explorers). When the ability
 * also has {T} in its cost the costs may be paid in either order (CR 601.2h), so its source is a legal choice: one
 * that starts untapped is tapped and then untapped, and one that starts tapped must be untapped first so that {T} can
 * be paid.
 */
@Component
public class UntapMultiplePermanentsCostHandler implements ChosenPermanentsCostHandler<UntapMultiplePermanentsCost> {

    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;
    private final TapUntapSupport tapUntapSupport;
    private final GameLogService gameLogService;

    public UntapMultiplePermanentsCostHandler(@Lazy GameQueryService gameQueryService,
                                              @Lazy PredicateEvaluationService predicateEvaluationService,
                                              @Lazy TapUntapSupport tapUntapSupport,
                                              @Lazy GameLogService gameLogService) {
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
        this.tapUntapSupport = tapUntapSupport;
        this.gameLogService = gameLogService;
    }

    @Override
    public Class<UntapMultiplePermanentsCost> costType() {
        return UntapMultiplePermanentsCost.class;
    }

    @Override
    public PermanentUse permanentUse() {
        return PermanentUse.KEEPS;
    }

    @Override
    public boolean anyController(UntapMultiplePermanentsCost cost) {
        return cost.opponentControlled();
    }

    @Override
    public int count(CostContext context, UntapMultiplePermanentsCost cost, int xValue) {
        return cost.count();
    }

    @Override
    public boolean canPay(CostContext context, UntapMultiplePermanentsCost cost, int xValue) {
        return candidates(context, cost, xValue).permanentIds().size() >= cost.count();
    }

    @Override
    public CostObjects candidates(CostContext context, UntapMultiplePermanentsCost cost, int xValue) {
        GameData gameData = context.gameData();
        return CostObjects.permanents(battlefields(context, cost).stream()
                .filter(permanent -> permanent.isTapped() || sourcePendingTap(context, cost, permanent))
                .filter(permanent -> !gameQueryService.cantBecomeUntapped(gameData, permanent))
                .filter(permanent -> !gameQueryService.cantBeChosen(gameData, permanent))
                .filter(permanent -> !cost.excludeSource() || !permanent.getId().equals(context.sourcePermanentId()))
                .filter(permanent -> predicateEvaluationService.matchesPermanentPredicate(gameData, permanent,
                        cost.filter()))
                .map(Permanent::getId)
                .toList());
    }

    /** The last pick must be a tapped source whose {T} is still to be paid, so that it can be. */
    @Override
    public List<UUID> choosableNext(CostContext context, UntapMultiplePermanentsCost cost, int xValue,
                                    List<UUID> chosenSoFar) {
        List<UUID> choosable = candidates(context, cost, xValue).permanentIds().stream()
                .filter(id -> !chosenSoFar.contains(id))
                .toList();
        if (mustUntapSource(context, cost, chosenSoFar) && choosable.contains(context.sourcePermanentId())) {
            return List.of(context.sourcePermanentId());
        }
        return choosable;
    }

    @Override
    public Optional<GameText> checkNext(CostContext context, UntapMultiplePermanentsCost cost, int xValue,
                                        List<UUID> chosenSoFar,
                                        Permanent chosen) {
        GameData gameData = context.gameData();
        if (cost.opponentControlled() && !battlefields(context, cost).contains(chosen)) {
            return Optional.of(GameText.plain("Must choose a permanent an opponent controls"));
        }
        if (!cost.opponentControlled() && !gameData.playerBattlefields.getOrDefault(context.payerId(), List.of())
                .contains(chosen)) {
            return Optional.of(GameText.plain("Must choose a permanent you control"));
        }
        if (chosenSoFar.contains(chosen.getId())) {
            return Optional.of(GameText.plain("Permanent was already chosen for this cost"));
        }
        if (!chosen.isTapped() && !sourcePendingTap(context, cost, chosen)) {
            return Optional.of(GameText.plain("Permanent is not tapped"));
        }
        if (gameQueryService.cantBecomeUntapped(gameData, chosen)) {
            return Optional.of(GameText.plain("Permanent can't become untapped"));
        }
        if (gameQueryService.cantBeChosen(gameData, chosen)) {
            return Optional.of(GameText.plain("That permanent can't be chosen"));
        }
        if (cost.excludeSource() && chosen.getId().equals(context.sourcePermanentId())) {
            return Optional.of(GameText.plain("Cannot untap the source permanent for this cost"));
        }
        if (!predicateEvaluationService.matchesPermanentPredicate(gameData, chosen, cost.filter())) {
            return Optional.of(GameText.plain("Permanent does not match the required predicate"));
        }
        if (mustUntapSource(context, cost, chosenSoFar) && !chosen.getId().equals(context.sourcePermanentId())) {
            return Optional.of(GameText.plain("The source must be untapped to pay its {T} cost"));
        }
        return Optional.empty();
    }

    @Override
    public Optional<GameText> check(CostContext context, UntapMultiplePermanentsCost cost, int xValue, CostObjects objects) {
        List<UUID> ids = objects.permanentIds();
        if (ids.size() != cost.count()) {
            return Optional.of(GameText.plain("Must untap " + cost.count() + " permanents"));
        }
        List<UUID> chosenSoFar = new ArrayList<>();
        for (UUID id : ids) {
            Permanent chosen = gameQueryService.findPermanentById(context.gameData(), id);
            if (chosen == null) {
                return Optional.of(GameText.plain("Permanent to untap not found on battlefield"));
            }
            Optional<GameText> refusal = checkNext(context, cost, xValue, chosenSoFar, chosen);
            if (refusal.isPresent()) {
                return refusal;
            }
            chosenSoFar.add(id);
        }
        return Optional.empty();
    }

    /**
     * Untaps the chosen permanents, each logged. The untapped source of an ability whose {T} is still to be paid is
     * marked to untap once that {T} taps it.
     */
    @Override
    public PaidCost pay(CostContext context, UntapMultiplePermanentsCost cost, int xValue, CostObjects objects) {
        GameData gameData = context.gameData();
        List<UUID> untapped = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        for (UUID id : objects.permanentIds()) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, id);
            if (permanent == null || !seen.add(id)) {
                continue;
            }
            if (sourcePendingTap(context, cost, permanent)) {
                permanent.setUntapAfterTapCost(true);
            } else {
                tapUntapSupport.untapPermanent(gameData, permanent);
            }
            untapped.add(id);
            if (gameLogService != null) {
                gameLogService.append(gameData, context.endLogLine(GameLog.builder()
                        .text(context.payer().getUsername() + " untaps ").card(permanent.getCard())).build());
            }
        }
        return new PaidCost(List.of(), untapped, null);
    }

    @Override
    public String cannotPayMessage(CostContext context, UntapMultiplePermanentsCost cost, int xValue) {
        return "Not enough tapped permanents to untap (need " + cost.count() + ", have "
                + candidates(context, cost, xValue).permanentIds().size() + ")";
    }

    @Override
    public String prompt(UntapMultiplePermanentsCost cost, List<UUID> chosenSoFar, int remaining) {
        return "Choose a tapped permanent to untap (" + remaining + " remaining).";
    }

    /** Whether the cost may untap the ability's own source, whose {T} is paid in the same payment. */
    private static boolean sourceTapsToo(CostContext context, UntapMultiplePermanentsCost cost) {
        return context.sourceTapsToo() && !cost.opponentControlled() && context.sourcePermanentId() != null;
    }

    /** The untapped source of an ability whose {T} cost is still to be paid; it counts as tapped. */
    private static boolean sourcePendingTap(CostContext context, UntapMultiplePermanentsCost cost,
                                            Permanent permanent) {
        return sourceTapsToo(context, cost) && !permanent.isTapped()
                && permanent.getId().equals(context.sourcePermanentId());
    }

    /** Whether the one pick left must be the source, tapped and still to pay its {T}. */
    private boolean mustUntapSource(CostContext context, UntapMultiplePermanentsCost cost, List<UUID> chosenSoFar) {
        if (!sourceTapsToo(context, cost) || cost.count() - chosenSoFar.size() != 1
                || chosenSoFar.contains(context.sourcePermanentId())) {
            return false;
        }
        Permanent source = gameQueryService.findPermanentById(context.gameData(), context.sourcePermanentId());
        return source != null && source.isTapped()
                && context.gameData().playerBattlefields.getOrDefault(context.payerId(), List.of()).contains(source);
    }

    /** The permanents the cost may be paid from: opponents' for an opponent-controlled cost, else the payer's. */
    private List<Permanent> battlefields(CostContext context, UntapMultiplePermanentsCost cost) {
        GameData gameData = context.gameData();
        if (!cost.opponentControlled()) {
            return gameData.playerBattlefields.getOrDefault(context.payerId(), List.of());
        }
        List<Permanent> candidates = new ArrayList<>();
        for (UUID ownerId : gameData.orderedPlayerIds) {
            if (!ownerId.equals(context.payerId())) {
                candidates.addAll(gameData.playerBattlefields.getOrDefault(ownerId, List.of()));
            }
        }
        return candidates;
    }
}
