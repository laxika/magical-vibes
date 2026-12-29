package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardPicks;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnTargetCardsFromGraveyardToHandEffect;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ReturnTargetCardsFromGraveyardToHandEffectHandler implements NormalEffectHandlerBean {

    private final GraveyardReturnSupport graveyardReturnSupport;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PredicateEvaluationService predicateEvaluationService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return ReturnTargetCardsFromGraveyardToHandEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var e = (ReturnTargetCardsFromGraveyardToHandEffect) effect;
        if (e.bargainedBattlefieldMaxManaValue() != null && entry.isKicked()) {
            CardPicks chosen = entry.takeCardPicks(entry.getResolvingEffectIndex());
            if (chosen != null) {
                returnToHandOrBattlefield(gameData, entry, e, chosen.answer());
                return;
            }
            List<Card> eligibleCards = entry.getTargetCardIdsForEffect(e).stream()
                    .map(cardId -> gameData.playerGraveyards
                            .getOrDefault(entry.getControllerId(), List.of()).stream()
                            .filter(card -> card.getId().equals(cardId))
                            .findFirst()
                            .orElse(null))
                    .filter(card -> card != null
                            && (e.filter() == null || predicateEvaluationService.matchesCardPredicate(
                            card, e.filter(), entry.getSourceObjectCardId(), gameData, entry.getControllerId()))
                            && gameData.manaValueOf(card) <= e.bargainedBattlefieldMaxManaValue()
                            // A card that can't enter can't be the one put onto the battlefield (CR 608.2d).
                            && !graveyardReturnSupport.isCardBlockedFromEnteringFromZone(
                            gameData, card, Zone.GRAVEYARD))
                    .toList();
            if (!eligibleCards.isEmpty()) {
                entry.setProgress(CardPicks.asking(entry.getResolvingEffectIndex()));
                interactionHandlerRegistry.begin(gameData, new PendingInteraction.MultiGraveyardChoice(
                        entry.getControllerId(), eligibleCards, 1,
                        "Choose up to one of those cards to put onto the battlefield instead of returning it to hand."));
                return;
            }
        }

        graveyardReturnSupport.processTargetedGraveyardCards(gameData, entry, entry.getTargetCardIdsForEffect(effect),
                (graveyard, card) -> {
                    UUID ownerId = findGraveyardOwner(gameData, graveyard, card);
                    graveyardReturnSupport.addCardToHandFromGraveyard(gameData, ownerId, ownerId, card);
                },
                " returns ", " from graveyard to hand.");
    }

    /** The targets return together: those of {@code battlefieldIds} to the battlefield, the others to their owner's hand. */
    private void returnToHandOrBattlefield(GameData gameData, StackEntry entry,
                                           ReturnTargetCardsFromGraveyardToHandEffect effect, List<UUID> battlefieldIds) {
        UUID controllerId = entry.getControllerId();
        graveyardReturnSupport.processTargetedGraveyardTargets(gameData, entry, entry.getTargetCardIdsForEffect(effect),
                (graveyard, card) -> {
                    if (battlefieldIds.contains(card.getId())) {
                        graveyardReturnSupport.putCardOntoBattlefield(gameData, controllerId, card);
                    } else {
                        graveyardReturnSupport.addCardToHandFromGraveyard(gameData, controllerId, controllerId, card);
                    }
                },
                " returns ", " from graveyard.");
    }

    private UUID findGraveyardOwner(GameData gameData, java.util.List<com.github.laxika.magicalvibes.model.Card> graveyard,
                                     com.github.laxika.magicalvibes.model.Card card) {
        if (card.getOwnerId() != null) {
            return card.getOwnerId();
        }
        return gameData.playerGraveyards.entrySet().stream()
                .filter(entry -> entry.getValue() == graveyard)
                 .map(java.util.Map.Entry::getKey)
                 .findFirst()
                 .orElseThrow(() -> new IllegalStateException("Returned card has no graveyard owner"));
    }
}
