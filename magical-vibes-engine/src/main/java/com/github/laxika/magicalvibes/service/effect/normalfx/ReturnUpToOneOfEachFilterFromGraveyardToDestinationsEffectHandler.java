package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.model.effect.ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffect;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffectHandler
        implements NormalEffectHandlerBean {

    private final GraveyardReturnSupport graveyardReturnSupport;
    private final PredicateEvaluationService predicateEvaluationService;
    private final PermanentRemovalService permanentRemovalService;
    private final AnimationSupport animationSupport;
    private final AmountEvaluationService amountEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var returnEffect = (ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffect) effect;
        List<Integer> groupSizes = entry.getTargetCardGroupSizes();
        if (groupSizes.size() != returnEffect.targetFilters().size()) {
            entry.setEventValue(0);
            return;
        }

        boolean allBattlefield = returnEffect.destinations().stream()
                .allMatch(destination -> destination == GraveyardChoiceDestination.BATTLEFIELD);
        int targetOffset = 0;
        int returnedCount = 0;
        List<UUID> battlefieldTargetIds = new ArrayList<>();
        for (int groupIndex = 0; groupIndex < groupSizes.size(); groupIndex++) {
            int groupSize = groupSizes.get(groupIndex);
            if (groupSize < 0 || targetOffset + groupSize > entry.getTargetCardIds().size()) {
                entry.setEventValue(0);
                return;
            }

            List<UUID> groupTargetIds = entry.getTargetCardIds().subList(targetOffset, targetOffset + groupSize);
            targetOffset += groupSize;
            List<UUID> legalTargetIds = new ArrayList<>();
            for (UUID targetId : groupTargetIds) {
                Card card = gameData.playerGraveyards.getOrDefault(entry.getControllerId(), List.of())
                        .stream().filter(candidate -> candidate.getId().equals(targetId)).findFirst().orElse(null);
                if (card != null && predicateEvaluationService.matchesCardPredicate(
                        card, returnEffect.targetFilters().get(groupIndex), entry.getCard().getId(), gameData)) {
                    legalTargetIds.add(targetId);
                }
            }

            GraveyardChoiceDestination destination = returnEffect.destinations().get(groupIndex);
            if (destination == GraveyardChoiceDestination.BATTLEFIELD) {
                if (allBattlefield || returnEffect.enterTapped()) {
                    battlefieldTargetIds.addAll(legalTargetIds);
                } else {
                    graveyardReturnSupport.processTargetedGraveyardCards(gameData, entry, legalTargetIds,
                            (graveyard, card) -> graveyardReturnSupport.putCardOntoBattlefield(
                                    gameData, entry.getControllerId(), card, null, null),
                            " returns ", " from graveyard to the battlefield.");
                }
            } else if (destination == GraveyardChoiceDestination.HAND) {
                returnedCount += graveyardReturnSupport.processTargetedGraveyardCards(gameData, entry, legalTargetIds,
                        (graveyard, card) -> graveyardReturnSupport.addCardToHandFromGraveyard(
                                gameData, entry.getControllerId(), entry.getControllerId(), card),
                        " returns ", " from graveyard to hand.");
            } else if (destination == GraveyardChoiceDestination.TOP_OF_OWNERS_LIBRARY) {
                returnedCount += graveyardReturnSupport.processTargetedGraveyardCards(gameData, entry, legalTargetIds,
                        (graveyard, card) -> gameData.playerDecks.get(entry.getControllerId()).addFirst(card),
                        " puts ", " from graveyard on top of their library.");
            }
        }

        if (!allBattlefield && battlefieldTargetIds.isEmpty()) {
            entry.setEventValue(returnedCount);
            return;
        }

        List<Card> battlefieldCards = battlefieldTargetIds.stream()
                .distinct()
                .map(targetId -> gameData.playerGraveyards.getOrDefault(entry.getControllerId(), List.of())
                        .stream().filter(card -> card.getId().equals(targetId)).findFirst().orElse(null))
                .filter(card -> card != null)
                .toList();
        if (!battlefieldCards.isEmpty()) {
            returnedCount += battlefieldCards.size();
            for (Card card : battlefieldCards) {
                permanentRemovalService.removeCardFromGraveyardById(gameData, card.getId());
            }
            AnimatePermanentsEffect animation = returnEffect.entersAnimatedAs();
            graveyardReturnSupport.putCardsOntoBattlefieldSimultaneously(
                    gameData, Map.of(entry.getControllerId(), battlefieldCards), returnEffect.enterTapped(), null,
                    animation == null ? null : permanent -> {
                        AmountContext context = AmountContext.forStackEntry(entry, null);
                        int power = animation.power() == null ? 0
                                : amountEvaluationService.evaluate(gameData, animation.power(), context);
                        int toughness = animation.toughness() == null ? 0
                                : amountEvaluationService.evaluate(gameData, animation.toughness(), context);
                        animationSupport.animatePermanently(gameData, permanent, animation, power, toughness,
                                entry.getCard().getName(), entry.getSourcePermanentId(), entry.getControllerId());
                    });
        }
        entry.setEventValue(returnedCount);
    }
}
