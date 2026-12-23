package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.BattlefieldEntryCard;
import com.github.laxika.magicalvibes.model.GraveyardReturnRiders;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.service.effect.AmountContext;
import com.github.laxika.magicalvibes.service.effect.AmountEvaluationService;
import com.github.laxika.magicalvibes.model.effect.ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffect;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffectHandler
        implements NormalEffectHandlerBean, GraveyardReturnRidersHandler {

    private final GraveyardReturnSupport graveyardReturnSupport;
    private final PredicateEvaluationService predicateEvaluationService;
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
                        card, returnEffect.targetFilters().get(groupIndex), entry.getSourceObjectCardId(), gameData)) {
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
        returnedCount += battlefieldCards.size();
        graveyardReturnSupport.returnOwnGraveyardCardsTogether(gameData, entry.getControllerId(), battlefieldCards,
                returnEffect.enterTapped(), returnEffect.entersAnimatedAs() == null ? null : returnEffect);
        entry.setEventValue(returnedCount);
    }

    /**
     * Makes a land this return puts onto the battlefield the creature it "is" as it enters ("they're 0/0 Elemental
     * creatures with haste"), so its own entry abilities and the replacements that check it see that creature. Called
     * by the entry batch, through {@link GraveyardReturnSupport#prepareReturnedEntry}, once for each member.
     */
    @Override
    public GraveyardReturnRiders prepareReturnedEntry(GameData gameData, BattlefieldEntryCard entering,
                                                      Permanent permanent) {
        var returnEffect = (ReturnUpToOneOfEachFilterFromGraveyardToDestinationsEffect) entering.returnRiders().effect();
        AnimatePermanentsEffect animation = returnEffect.entersAnimatedAs();
        StackEntry entry = GraveyardReturnSupport.resolvingEntry(gameData);
        if (animation != null && entry != null) {
            AmountContext context = AmountContext.forStackEntry(entry, null);
            int power = animation.power() == null ? 0
                    : amountEvaluationService.evaluate(gameData, animation.power(), context);
            int toughness = animation.toughness() == null ? 0
                    : amountEvaluationService.evaluate(gameData, animation.toughness(), context);
            animationSupport.animatePermanently(gameData, permanent, animation, power, toughness,
                    entry.getCard().getName(), entry.getSourcePermanentId(), entry.getControllerId());
        }
        return entering.returnRiders().preparedWith(false);
    }

    /** Nothing more: what this return gives its lands applies as they enter. */
    @Override
    public void finishReturnedEntries(GameData gameData, CardEffect effect,
                                      List<GraveyardReturnSupport.ReturnedEntry> returned) {
    }
}
