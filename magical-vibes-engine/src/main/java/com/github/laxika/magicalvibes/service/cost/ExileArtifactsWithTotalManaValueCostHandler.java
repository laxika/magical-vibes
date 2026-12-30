package com.github.laxika.magicalvibes.service.cost;

import com.github.laxika.magicalvibes.model.CountWords;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.effect.ExileArtifactsWithTotalManaValueCost;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Pays {@link ExileArtifactsWithTotalManaValueCost}: other artifacts its payer controls that the cost's filter allows,
 * at least its minimum count (exactly that many unless it allows more), are exiled together as one event, linked to
 * the source when the cost tracks them. Their total mana value, read as they are chosen, is the ability's X.
 */
@Component
public class ExileArtifactsWithTotalManaValueCostHandler implements CostHandler<ExileArtifactsWithTotalManaValueCost> {

    private final PermanentMovePaymentSupport move;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;

    public ExileArtifactsWithTotalManaValueCostHandler(PermanentMovePaymentSupport move,
                                                       @Lazy GameQueryService gameQueryService,
                                                       @Lazy PredicateEvaluationService predicateEvaluationService) {
        this.move = move;
        this.gameQueryService = gameQueryService;
        this.predicateEvaluationService = predicateEvaluationService;
    }

    @Override
    public Class<ExileArtifactsWithTotalManaValueCost> costType() {
        return ExileArtifactsWithTotalManaValueCost.class;
    }

    @Override
    public boolean canPay(CostContext context, ExileArtifactsWithTotalManaValueCost cost, int xValue) {
        return candidates(context, cost, xValue).permanentIds().size() >= cost.minimumCount();
    }

    /** The other artifacts the payer controls that may be chosen and that the cost's filter allows. */
    @Override
    public CostObjects candidates(CostContext context, ExileArtifactsWithTotalManaValueCost cost, int xValue) {
        GameData gameData = context.gameData();
        FilterContext filterContext = FilterContext.of(gameData).withSourcePermanentId(context.sourcePermanentId());
        return CostObjects.permanents(gameData.playerBattlefields.getOrDefault(context.payerId(), List.of()).stream()
                .filter(candidate -> !candidate.getId().equals(context.sourcePermanentId()))
                .filter(candidate -> gameQueryService.isArtifact(gameData, candidate))
                .filter(candidate -> !gameQueryService.cantBeChosen(gameData, candidate))
                .filter(candidate -> cost.filter() == null
                        || predicateEvaluationService.matchesPermanentPredicate(candidate, cost.filter(), filterContext))
                .map(Permanent::getId)
                .toList());
    }

    /**
     * The greatest X the cost could give: the total mana value of every candidate, or of the costliest minimum count
     * of them when it takes exactly that many.
     */
    public int maximumX(CostContext context, ExileArtifactsWithTotalManaValueCost cost) {
        List<UUID> candidateIds = candidates(context, cost, 0).permanentIds();
        return candidateIds.stream()
                .map(permanentId -> gameQueryService.findPermanentById(context.gameData(), permanentId))
                .filter(Objects::nonNull)
                .mapToInt(permanent -> gameQueryService.getPermanentManaValue(context.gameData(), permanent))
                .sorted()
                .skip(cost.allowsAdditionalArtifacts() ? 0 : Math.max(0, candidateIds.size() - cost.minimumCount()))
                .sum();
    }

    /** The total mana value of the permanents {@code permanentIds}, the X they give the ability. */
    public int totalManaValue(GameData gameData, List<UUID> permanentIds) {
        return permanentIds.stream()
                .map(permanentId -> gameQueryService.findPermanentById(gameData, permanentId))
                .filter(Objects::nonNull)
                .mapToInt(permanent -> gameQueryService.getPermanentManaValue(gameData, permanent))
                .sum();
    }

    @Override
    public Optional<CostQuestion> question(CostContext context, ExileArtifactsWithTotalManaValueCost cost, int xValue) {
        int least = Math.max(1, cost.minimumCount());
        CostObjects candidates = candidates(context, cost, xValue);
        return Optional.of(cost.allowsAdditionalArtifacts()
                ? CostQuestion.between(least, Integer.MAX_VALUE, candidates, "other artifacts", "to exile")
                : CostQuestion.exactly(least, candidates, least == 1 ? "another artifact"
                : CountWords.of(least) + " other artifacts", "to exile"));
    }

    @Override
    public Optional<GameText> cannotPay(CostContext context, ExileArtifactsWithTotalManaValueCost cost, int xValue) {
        return canPay(context, cost, xValue) ? Optional.empty()
                : Optional.of(GameText.plain("Must control at least " + cost.minimumCount()
                + " other artifacts to exile as a cost"));
    }

    @Override
    public List<UUID> taken(CostContext context, ExileArtifactsWithTotalManaValueCost cost, CostObjects objects) {
        return objects.permanentIds();
    }

    @Override
    public Optional<GameText> check(CostContext context, ExileArtifactsWithTotalManaValueCost cost, int xValue,
                                    CostObjects objects) {
        List<UUID> permanentIds = objects.permanentIds();
        if (permanentIds.isEmpty()) {
            return Optional.of(GameText.plain("At least one artifact must be selected"));
        }
        if (permanentIds.size() < cost.minimumCount()
                || (!cost.allowsAdditionalArtifacts() && permanentIds.size() > cost.minimumCount())) {
            return Optional.of(GameText.plain("Must select exactly " + cost.minimumCount()
                    + " artifacts for this cost"));
        }
        if (new HashSet<>(permanentIds).size() != permanentIds.size()) {
            return Optional.of(GameText.plain("Duplicate permanent IDs in selection"));
        }
        GameData gameData = context.gameData();
        FilterContext filterContext = FilterContext.of(gameData).withSourcePermanentId(context.sourcePermanentId());
        for (UUID permanentId : permanentIds) {
            Permanent chosen = gameQueryService.findPermanentById(gameData, permanentId);
            if (chosen == null
                    || !context.payerId().equals(gameQueryService.findPermanentController(gameData, permanentId))
                    || permanentId.equals(context.sourcePermanentId())
                    || !gameQueryService.isArtifact(gameData, chosen)
                    || (cost.filter() != null
                    && !predicateEvaluationService.matchesPermanentPredicate(chosen, cost.filter(), filterContext))) {
                return Optional.of(GameText.plain("A selected permanent is no longer another artifact you control"));
            }
        }
        return Optional.empty();
    }

    /** Exiles the artifacts together as one event (CR 603.2c); their total mana value is the X. */
    @Override
    public PaidCost pay(CostContext context, ExileArtifactsWithTotalManaValueCost cost, int xValue,
                        CostObjects objects) {
        GameData gameData = context.gameData();
        List<Permanent> chosen = new ArrayList<>();
        for (UUID permanentId : objects.permanentIds()) {
            Permanent artifact = gameQueryService.findPermanentById(gameData, permanentId);
            if (artifact == null) {
                throw new IllegalStateException("A selected artifact is no longer on the battlefield");
            }
            chosen.add(artifact);
        }
        int total = totalManaValue(gameData, objects.permanentIds());
        return move.move(context, chosen, PermanentMovePaymentSupport.MoveTo.EXILE,
                cost.trackWithSource() ? context.sourcePermanentId() : null).withXValue(total);
    }
}
