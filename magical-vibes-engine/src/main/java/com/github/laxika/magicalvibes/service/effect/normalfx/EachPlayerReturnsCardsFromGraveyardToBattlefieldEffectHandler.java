package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.PendingGraveyardReturnChoice;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.EachPlayerReturnsCardsFromGraveyardToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import com.github.laxika.magicalvibes.model.PendingGraveyardReturnBatch;

/**
 * Each named player's graveyard return: the players {@code players} names (in APNAP order, CR 101.4) take their matching
 * cards or queue their choices, then every chosen card enters at once.
 */
@Component
@RequiredArgsConstructor
public class EachPlayerReturnsCardsFromGraveyardToBattlefieldEffectHandler implements NormalEffectHandlerBean {

    private final PredicateEvaluationService predicateEvaluationService;
    private final GameLogService gameLogService;
    private final GraveyardReturnSupport graveyardReturnSupport;
    private final GraveyardService graveyardService;
    private final SubjectResolutionService subjectResolutionService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return EachPlayerReturnsCardsFromGraveyardToBattlefieldEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (EachPlayerReturnsCardsFromGraveyardToBattlefieldEffect) effect;
        // "All cards with the same name as that spell" is read from the entry's triggering spell as it resolves.
        CardPredicate filter = AmountEvaluationService.bindTriggeringSpellName(gameData, e.filter(), entry);

        gameData.pendingGraveyardReturnBatch = new PendingGraveyardReturnBatch(
                entry.getControllerId(), List.of(), Map.of(), e.underOwnersControl(),
                true, e.enterTapped(), e.enterWithCounter());
        Map<UUID, List<String>> returnedNamesByPlayer = new LinkedHashMap<>();
        graveyardService.beginGraveyardLeaveBatch(gameData);
        try {
            for (UUID playerId : subjectResolutionService.players(gameData, entry, effect, e.players())) {
                List<Card> graveyard = gameData.playerGraveyards.get(playerId);
                if (graveyard == null || graveyard.isEmpty()) {
                    continue;
                }

                Set<UUID> trackedIds = e.fromBattlefieldThisTurn()
                        ? com.github.laxika.magicalvibes.model.rules.DepartureHistory.cardIdsPutIntoGraveyardFromBattlefield(gameData.turnHistory())
                        : null;
                List<Card> matching = new ArrayList<>();
                for (Card card : graveyard) {
                    if ((trackedIds == null || trackedIds.contains(card.getId()))
                            && predicateEvaluationService.matchesCardPredicate(card, filter, null, gameData)) {
                        matching.add(card);
                    }
                }

                if (matching.isEmpty()) {
                    String playerName = gameData.playerIdToName.get(playerId);
                    String filterLabel = CardPredicateUtils.describeFilter(filter);
                    gameLogService.append(gameData,
                            GameLog.text(playerName + " has no " + filterLabel + "s in their graveyard."));
                    continue;
                }

                if (matching.size() <= e.maxCount()) {
                    List<Card> removed = new ArrayList<>();
                    for (Card card : matching) {
                        graveyard.remove(card);
                        graveyardService.notifyCardsLeftGraveyard(gameData, playerId, card);
                        removed.add(card);
                    }
                    for (Card card : removed) {
                        gameData.pendingGraveyardReturnBatch = gameData.pendingGraveyardReturnBatch.add(card, playerId);
                    }
                    returnedNamesByPlayer.put(playerId, removed.stream().map(Card::getName).toList());
                } else {
                    gameData.pendingGraveyardReturnQueue.add(
                            new PendingGraveyardReturnChoice(playerId, e.maxCount(), filter,
                                    GraveyardChoiceDestination.BATTLEFIELD, true,
                                    e.mandatory(), e.fromBattlefieldThisTurn()));
                }
            }
        } finally {
            graveyardService.endGraveyardLeaveBatch(gameData);
        }

        for (Map.Entry<UUID, List<String>> returned : returnedNamesByPlayer.entrySet()) {
            String playerName = gameData.playerIdToName.get(returned.getKey());
            gameLogService.append(gameData,
                    GameLog.text(playerName + " returns " + String.join(", ", returned.getValue())
                            + " from graveyard to the battlefield."));
        }

        graveyardReturnSupport.beginNextGraveyardReturnFromQueue(gameData);
    }
}
