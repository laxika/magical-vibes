package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentAction;
import com.github.laxika.magicalvibes.model.action.DelayedPermanentActionKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.battlefield.DelayedPermanentActions;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;

/**
 * "You may put a [filter] card from your hand or graveyard onto the battlefield": offers the matching cards of both
 * zones as one choice of up to one, then puts the chosen card onto the battlefield.
 */
@Component
@RequiredArgsConstructor
public class PutCardFromHandOrGraveyardOntoBattlefieldSupport {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PredicateEvaluationService predicateEvaluationService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final GraveyardService graveyardService;
    private final GameLogService gameLogService;
    private final GraveyardReturnSupport graveyardReturnSupport;
    private final GameQueryService gameQueryService;

    public void beginChoice(GameData gameData, UUID playerId, CardPredicate predicate, String label,
                            UUID sourceCardId, String sourceCardName, CounterType enterWithCounter,
                            int enterWithCounterCount, boolean grantHaste, boolean returnToHandAtEndStep,
                            boolean handleCreatureEtbAndLegendRule) {
        List<UUID> validCardIds = new ArrayList<>();
        addMatchingCardIds(validCardIds, gameData.playerHands.get(playerId), Zone.HAND, predicate,
                sourceCardId, gameData, playerId);
        addMatchingCardIds(validCardIds, gameData.playerGraveyards.get(playerId), Zone.GRAVEYARD, predicate,
                sourceCardId, gameData, playerId);
        if (validCardIds.isEmpty()) {
            return;
        }

        interactionHandlerRegistry.begin(gameData,
                new PendingInteraction.PutCardFromHandOrGraveyardChoice(
                        playerId, validCardIds, label, sourceCardName, enterWithCounter, enterWithCounterCount,
                        grantHaste, returnToHandAtEndStep, handleCreatureEtbAndLegendRule));
    }

    public void applyChoice(GameData gameData, UUID playerId, UUID chosenCardId, String sourceCardName,
                            CounterType enterWithCounter, int enterWithCounterCount,
                            boolean grantHaste, boolean returnToHandAtEndStep,
                            boolean handleCreatureEtbAndLegendRule) {
        Card chosen = removeCard(gameData.playerHands.get(playerId), chosenCardId);
        String zone = "hand";
        if (chosen == null) {
            chosen = removeCard(gameData.playerGraveyards.get(playerId), chosenCardId);
            zone = "graveyard";
            if (chosen != null) {
                graveyardService.notifyCardsLeftGraveyard(gameData, playerId, chosen);
            }
        }
        if (chosen == null) {
            throw new IllegalStateException("Chosen card is no longer in an eligible zone");
        }

        Permanent permanent = new Permanent(chosen, "hand".equals(zone) ? Zone.HAND : Zone.GRAVEYARD);
        if (grantHaste) {
            gameData.addEffectOnPermanent(sourceCardName, null, playerId, new GrantKeywordEffect(Keyword.HASTE, Subjects.target()), permanent.getId(), Duration.UNTIL_END_OF_TURN);
        }
        EnterWithCountersEffect enterWithCounters = enterWithCounter != null && enterWithCounterCount > 0
                ? new EnterWithCountersEffect(enterWithCounter, new Fixed(enterWithCounterCount))
                : null;
        battlefieldEntryService.putPermanentOntoBattlefield(gameData, playerId, permanent,
                battlefieldEntryService.snapshotEnterTappedTypes(gameData), List.of(), enterWithCounters);
        if (handleCreatureEtbAndLegendRule) {
            graveyardReturnSupport.handleCreatureEtbAndLegendRule(gameData, playerId, permanent, chosen);
        }
        if (returnToHandAtEndStep) {
            DelayedPermanentActions.scheduleForResolution(gameData, playerId, permanent,
                    new DelayedPermanentAction(permanent.getId(),
                            DelayedPermanentActionKind.RETURN_TO_HAND_AT_END_STEP),
                    ActivePlayer.ANY);
        }
        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(playerId) + " puts "
                + chosen.getName() + " from their " + zone + " onto the battlefield ("
                + sourceCardName + ")."));
    }

    private void addMatchingCardIds(List<UUID> destination, List<Card> cards, Zone origin, CardPredicate predicate,
                                    UUID sourceCardId, GameData gameData, UUID playerId) {
        if (cards == null) {
            return;
        }
        for (Card card : cards) {
            if (predicateEvaluationService.matchesCardPredicate(card, predicate, sourceCardId,
                    gameData, playerId)
                    && !gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, origin)) {
                destination.add(card.getId());
            }
        }
    }

    private Card removeCard(List<Card> cards, UUID cardId) {
        if (cards == null) {
            return null;
        }
        for (int i = 0; i < cards.size(); i++) {
            Card card = cards.get(i);
            if (card.getId().equals(cardId)) {
                cards.remove(i);
                return card;
            }
        }
        return null;
    }
}
