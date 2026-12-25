package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.ChosenOpponentFollowUp;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.TapAndChooseOpponentGainsControlOfSourceAndMatchingPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

/**
 * Resolves the non-targeting opponent choice for a tap-and-control effect.
 */
@Component
@RequiredArgsConstructor
public class TapAndChooseOpponentGainsControlOfSourceAndMatchingPermanentsEffectHandler
        implements NormalEffectHandlerBean {

    private final GameQueryService gameQueryService;
    private final ChosenOpponentSupport chosenOpponentSupport;
    private final PredicateEvaluationService predicateEvaluationService;
    private final TapUntapSupport tapUntapSupport;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return TapAndChooseOpponentGainsControlOfSourceAndMatchingPermanentsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var tapAndControl = (TapAndChooseOpponentGainsControlOfSourceAndMatchingPermanentsEffect) effect;
        UUID sourcePermanentId = entry.getSourcePermanentId();
        Permanent source = sourcePermanentId == null
                ? null
                : gameQueryService.findPermanentById(gameData, sourcePermanentId);

        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceCardId(entry.getCard().getId())
                .withSourcePermanentId(entry.getSourcePermanentId())
                .withSourceControllerId(entry.getControllerId());
        LinkedHashSet<UUID> affectedPermanentIds = new LinkedHashSet<>();
        if (source != null) {
            affectedPermanentIds.add(source.getId());
        }
        gameData.forEachPermanent((playerId, permanent) -> {
            if (predicateEvaluationService.matchesPermanentPredicate(
                    permanent, tapAndControl.filter(), filterContext)) {
                affectedPermanentIds.add(permanent.getId());
            }
        });

        if (affectedPermanentIds.isEmpty()) {
            return;
        }

        for (UUID affectedPermanentId : affectedPermanentIds) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, affectedPermanentId);
            if (permanent != null) {
                tapUntapSupport.tapPermanent(gameData, permanent);
            }
        }

        chosenOpponentSupport.chooseThen(gameData, entry.getControllerId(), entry.getCard().getName(),
                new ChosenOpponentFollowUp.GainControlOfPermanents(List.copyOf(affectedPermanentIds),
                        entry.getCard().getName()));
    }
}
