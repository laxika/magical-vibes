package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ExchangeControlOfAllMatchingPermanentsWithTargetPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.service.battlefield.CreatureControlService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Resolves a mass control exchange by collecting both sides before applying any control changes. If any collected
 * permanent can't be controlled by other players, the entire exchange can't be completed, so none of it happens
 * (CR 701.12a).
 */
@Component
@RequiredArgsConstructor
public class ExchangeControlOfAllMatchingPermanentsWithTargetPlayerEffectHandler
        implements NormalEffectHandlerBean {

    private final CreatureControlService creatureControlService;
    private final GameQueryService gameQueryService;
    private final PredicateEvaluationService predicateEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ExchangeControlOfAllMatchingPermanentsWithTargetPlayerEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var exchange = (ExchangeControlOfAllMatchingPermanentsWithTargetPlayerEffect) effect;
        UUID controllerId = entry.getControllerId();
        UUID targetPlayerId = entry.getTargetId();
        if (targetPlayerId == null || !gameData.playerIds.contains(targetPlayerId)
                || controllerId.equals(targetPlayerId)) {
            return;
        }

        FilterContext filterContext = FilterContext.of(gameData).withSourceControllerId(controllerId);
        List<Permanent> controlledPermanents = matchingPermanents(gameData, controllerId, exchange, filterContext);
        List<Permanent> targetPermanents = matchingPermanents(gameData, targetPlayerId, exchange, filterContext);
        if (controlledPermanents.stream().anyMatch(permanent -> gameQueryService.cantBeControlledByOtherPlayers(gameData, permanent))
                || targetPermanents.stream().anyMatch(permanent -> gameQueryService.cantBeControlledByOtherPlayers(gameData, permanent))) {
            return;
        }
        GainControlOfTargetEffect controlEffect = new GainControlOfTargetEffect(exchange.duration());
        // Both players gain control at the same time (CR 701.12b).
        List<CreatureControlService.ControlGrant> grants = new ArrayList<>();
        controlledPermanents.forEach(permanent ->
                grants.add(new CreatureControlService.ControlGrant(permanent, targetPlayerId)));
        targetPermanents.forEach(permanent ->
                grants.add(new CreatureControlService.ControlGrant(permanent, controllerId)));
        creatureControlService.applyControlEffects(gameData, grants, controlEffect, exchange.duration(), null,
                entry.getCard().getName());
    }

    private List<Permanent> matchingPermanents(GameData gameData, UUID playerId,
                                               ExchangeControlOfAllMatchingPermanentsWithTargetPlayerEffect exchange,
                                               FilterContext filterContext) {
        List<Permanent> battlefield = gameData.playerBattlefields.get(playerId);
        if (battlefield == null) {
            return List.of();
        }

        List<Permanent> matching = new ArrayList<>();
        for (Permanent permanent : List.copyOf(battlefield)) {
            if (exchange.filter() == null
                    || predicateEvaluationService.matchesPermanentPredicate(permanent, exchange.filter(), filterContext)) {
                matching.add(permanent);
            }
        }
        return matching;
    }
}
