package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.CardChoiceContext;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.text.GameText;
import com.github.laxika.magicalvibes.service.FaceDownVisibility;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Permanent;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.aura.AuraAttachmentService;
import com.github.laxika.magicalvibes.service.battlefield.BattlefieldEntryService;
import com.github.laxika.magicalvibes.service.filter.PredicateEvaluationService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class PutUpToCardsFromHandOntoBattlefieldSupport {

    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final PredicateEvaluationService predicateEvaluationService;
    private final BattlefieldEntryService battlefieldEntryService;
    private final GameLogService gameLogService;
    private final GraveyardService graveyardService;
    private final AuraAttachmentService auraAttachmentService;
    private final GameQueryService gameQueryService;

    /**
     * Asks {@code entry}'s controller which of the matching cards of their hand, and graveyard when
     * {@code includeGraveyard}, {@code effect} puts onto the battlefield.
     */
    public void beginChoice(GameData gameData, StackEntry entry, CardEffect effect, CardPredicate predicate,
                            int maxCount, boolean includeGraveyard, boolean enterTapped) {
        if (maxCount <= 0) {
            return;
        }
        UUID playerId = entry.getControllerId();
        UUID sourceCardId = entry.getCard().getId();
        List<Card> hand = gameData.playerHands.get(playerId);
        List<Card> choices = new ArrayList<>();
        if (hand != null) {
            for (Card card : hand) {
                if (predicateEvaluationService.matchesCardPredicate(card, predicate, sourceCardId,
                        gameData, playerId)
                        && !gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, Zone.HAND)) {
                    choices.add(card);
                }
            }
        }
        if (includeGraveyard) {
            List<Card> graveyard = gameData.playerGraveyards.get(playerId);
            if (graveyard != null) {
                for (Card card : graveyard) {
                    if (predicateEvaluationService.matchesCardPredicate(card, predicate, sourceCardId,
                            gameData, playerId)
                            && !gameQueryService.isCardBlockedFromEnteringFromZone(gameData, card, Zone.GRAVEYARD)) {
                        choices.add(card);
                    }
                }
            }
        }

        if (choices.isEmpty()) {
            return;
        }

        int most = Math.min(maxCount, choices.size());
        interactionHandlerRegistry.begin(gameData, PendingInteraction.CardPick.upTo(most, playerId, choices,
                GameText.plain("Choose up to " + most + " permanent cards from your hand"
                        + (includeGraveyard ? " and/or graveyard" : "") + " to put onto the battlefield"
                        + (enterTapped ? " tapped" : "") + "."),
                new CardChoiceContext.ForEffect(effect)));
    }

    /** Puts the chosen cards onto the battlefield together, each from the zone it is in. */
    public void applyPutChoice(GameData gameData, StackEntry entry, UUID playerId, List<Card> chosen,
                               boolean includeGraveyard, boolean enterTapped) {
        List<Card> hand = gameData.playerHands.get(playerId);
        List<Card> graveyard = includeGraveyard ? gameData.playerGraveyards.get(playerId) : null;
        if ((hand == null && graveyard == null) || chosen.isEmpty()) {
            return;
        }

        Set<UUID> chosenIds = chosen.stream().map(Card::getId).collect(Collectors.toSet());
        boolean hasChosenGraveyardCard = graveyard != null && graveyard.stream()
                .anyMatch(card -> chosenIds.contains(card.getId()));
        List<Card> chosenCards = new ArrayList<>();
        if (hasChosenGraveyardCard) {
            graveyardService.beginGraveyardLeaveBatch(gameData);
        }
        try {
            if (hand != null) {
                hand.removeIf(card -> {
                    if (chosenIds.contains(card.getId()) && !auraAttachmentService.hasNothingToEnchant(gameData, card, playerId)) {
                        chosenCards.add(card);
                        return true;
                    }
                    return false;
                });
            }
            List<Card> chosenGraveyardCards = new ArrayList<>();
            if (graveyard != null) {
                graveyard.removeIf(card -> {
                    if (chosenIds.contains(card.getId())) {
                        chosenCards.add(card);
                        chosenGraveyardCards.add(card);
                        return true;
                    }
                    return false;
                });
            }
            if (!chosenGraveyardCards.isEmpty()) {
                graveyardService.notifyCardsLeftGraveyard(gameData, playerId, chosenGraveyardCards);
            }

            Set<com.github.laxika.magicalvibes.model.CardType> enterTappedTypes =
                    battlefieldEntryService.snapshotEnterTappedTypes(gameData);
            List<Permanent> alreadyEntered = new ArrayList<>();
            for (Card card : chosenCards) {
                Permanent permanent = new Permanent(card,
                        chosenGraveyardCards.contains(card) ? Zone.GRAVEYARD : Zone.HAND);
                if (chosenGraveyardCards.contains(card)) {
                    permanent.setEnteredFromGraveyardOwnerId(playerId);
                }
                if (enterTapped) {
                    permanent.tap();
                }
                battlefieldEntryService.putPermanentOntoBattlefield(gameData, playerId, permanent,
                        enterTappedTypes, List.copyOf(alreadyEntered));
                alreadyEntered.add(permanent);
            }
        } finally {
            if (hasChosenGraveyardCard) {
                graveyardService.endGraveyardLeaveBatch(gameData);
            }
        }
        for (Card card : chosenCards) {
            battlefieldEntryService.handleCreatureEnteredBattlefield(gameData, playerId, card, null, false);
        }

        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(playerId) + " puts "
                + chosenCards.size() + (chosenCards.size() == 1 ? " card" : " cards")
                + (includeGraveyard ? " from their hand and/or graveyard" : " from their hand")
                + " onto the battlefield (" + FaceDownVisibility.ref(gameData, entry).renderPublic() + ")."));
    }
}
