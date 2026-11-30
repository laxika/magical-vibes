package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.effect.AsksDeathReplacementsFirst;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MultiPermanentChoiceContext;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerChoosesOpponentPermanentToDestroyEffect;
import com.github.laxika.magicalvibes.model.filter.FilterContext;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.input.PlayerInputService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

/** Resolves sequential choices before destroying all chosen permanents together. */
@Component
@RequiredArgsConstructor
public class EachPlayerChoosesOpponentPermanentToDestroyEffectHandler implements NormalEffectHandlerBean, AsksDeathReplacementsFirst {

    private final DestructionSupport destructionSupport;
    private final GameQueryService gameQueryService;
    private final PlayerInputService playerInputService;
    private final PredicateEvaluationService predicateEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EachPlayerChoosesOpponentPermanentToDestroyEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var destroyEffect = (EachPlayerChoosesOpponentPermanentToDestroyEffect) effect;
        UUID controllerId = entry.getControllerId();
        List<UUID> playerOrder = destroyEffect.startWithNextOpponent()
                ? orderStartingWithNextOpponent(gameData, controllerId)
                : orderStartingWith(gameData, controllerId);
        beginNextChoice(gameData, playerOrder, List.of(),
                destroyEffect.filter(), entry.getCard().getId(), controllerId, entry.getCard().getName(),
                destroyEffect.opponentsOfSourceController(), destroyEffect.mandatory());
    }

    public void completeChoice(GameData gameData, List<UUID> permanentIds,
                               MultiPermanentChoiceContext.EachPlayerChoosesOpponentPermanentToDestroy context) {
        List<UUID> chosenIds = new ArrayList<>(context.chosenIds());
        chosenIds.addAll(permanentIds);
        beginNextChoice(gameData, context.remainingPlayerIds(), chosenIds, context.filter(),
                context.sourceCardId(), context.sourceControllerId(), context.sourceName(),
                context.opponentsOfSourceController(), context.mandatory());
    }

    private void beginNextChoice(GameData gameData, List<UUID> remainingPlayerIds, List<UUID> chosenIds,
                                 PermanentPredicate filter, UUID sourceCardId, UUID sourceControllerId,
                                 String sourceName, boolean opponentsOfSourceController, boolean mandatory) {
        if (remainingPlayerIds.isEmpty()) {
            destroyChosen(gameData, chosenIds, sourceName);
            return;
        }

        UUID choosingPlayerId = remainingPlayerIds.getFirst();
        List<UUID> nextRemainingPlayerIds = remainingPlayerIds.size() > 1
                ? List.copyOf(remainingPlayerIds.subList(1, remainingPlayerIds.size()))
                : List.of();
        List<UUID> candidates = opponentPermanentIds(gameData,
                opponentsOfSourceController ? sourceControllerId : choosingPlayerId, filter,
                sourceCardId, sourceControllerId);
        if (candidates.isEmpty()) {
            beginNextChoice(gameData, nextRemainingPlayerIds, chosenIds, filter, sourceCardId,
                    sourceControllerId, sourceName, opponentsOfSourceController, mandatory);
            return;
        }

        playerInputService.beginMultiPermanentChoice(gameData, choosingPlayerId, candidates, 1,
                new MultiPermanentChoiceContext.EachPlayerChoosesOpponentPermanentToDestroy(
                        nextRemainingPlayerIds, chosenIds, filter, sourceCardId, sourceControllerId, sourceName,
                        opponentsOfSourceController, mandatory),
                sourceName + (mandatory
                        ? " — Choose a permanent an opponent controls to destroy."
                        : " — Choose up to one permanent an opponent controls to destroy."));
    }

    private List<UUID> opponentPermanentIds(GameData gameData, UUID choosingPlayerId,
                                             PermanentPredicate filter, UUID sourceCardId,
                                             UUID sourceControllerId) {
        FilterContext filterContext = FilterContext.of(gameData)
                .withSourceCardId(sourceCardId)
                .withSourceControllerId(sourceControllerId);
        List<UUID> candidateIds = new ArrayList<>();
        for (UUID controllerId : gameData.orderedPlayerIds) {
            if (controllerId.equals(choosingPlayerId)) {
                continue;
            }
            List<Permanent> battlefield = gameData.playerBattlefields.get(controllerId);
            if (battlefield == null) {
                continue;
            }
            for (Permanent permanent : battlefield) {
                if (predicateEvaluationService.matchesPermanentPredicate(permanent, filter, filterContext)
                        && !gameQueryService.cantBeChosen(gameData, permanent)) {
                    candidateIds.add(permanent.getId());
                }
            }
        }
        return candidateIds;
    }

    private void destroyChosen(GameData gameData, List<UUID> chosenIds, String sourceName) {
        List<Permanent> toDestroy = new ArrayList<>();
        for (UUID permanentId : new LinkedHashSet<>(chosenIds)) {
            Permanent permanent = gameQueryService.findPermanentById(gameData, permanentId);
            if (permanent != null) {
                toDestroy.add(permanent);
            }
        }
        destructionSupport.destroyBatch(gameData, toDestroy, sourceName, false);
    }

    private List<UUID> orderStartingWith(GameData gameData, UUID firstPlayerId) {
        List<UUID> orderedPlayerIds = new ArrayList<>(gameData.orderedPlayerIds);
        int firstIndex = orderedPlayerIds.indexOf(firstPlayerId);
        if (firstIndex <= 0) {
            return orderedPlayerIds;
        }
        List<UUID> rotated = new ArrayList<>(orderedPlayerIds.subList(firstIndex, orderedPlayerIds.size()));
        rotated.addAll(orderedPlayerIds.subList(0, firstIndex));
        return rotated;
    }

    private List<UUID> orderStartingWithNextOpponent(GameData gameData, UUID controllerId) {
        List<UUID> orderedPlayerIds = new ArrayList<>(gameData.orderedPlayerIds);
        int controllerIndex = orderedPlayerIds.indexOf(controllerId);
        if (controllerIndex < 0 || orderedPlayerIds.isEmpty()) {
            return orderedPlayerIds;
        }
        UUID nextPlayerId = orderedPlayerIds.get((controllerIndex + 1) % orderedPlayerIds.size());
        return orderStartingWith(gameData, nextPlayerId);
    }
}
