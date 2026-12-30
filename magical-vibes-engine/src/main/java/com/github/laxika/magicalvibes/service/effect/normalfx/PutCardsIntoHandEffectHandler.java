package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.model.LastKnownCardStats;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ExiledCardEntry;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.OutsideGameCards;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Resolves {@link PutCardsIntoHandEffect}: each card its subject names in a public zone, revealed in a library, or
 * outside the game goes to its owner's hand (CR 400.3).
 * It never prompts, and records a {@link StepKind#RETURN} step of the cards it put into a hand.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PutCardsIntoHandEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GameLogService gameLogService;
    private final GraveyardService graveyardService;
    private final PermanentRemovalService permanentRemovalService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutCardsIntoHandEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var put = (PutCardsIntoHandEffect) effect;
        List<SubjectResolutionService.LocatedCard> named =
                subjectResolutionService.locatedCards(gameData, entry, put, put.cards());
        // "Damage equal to that card's power": a card from a graveyard as it last existed there (CR 608.2h).
        List<LastKnownCardStats> asInGraveyard = gameQueryService.asInGraveyard(gameData, named.stream()
                .filter(located -> located.zone() == Zone.GRAVEYARD)
                .map(SubjectResolutionService.LocatedCard::card).toList());
        returnFromGraveyards(gameData, named);
        for (SubjectResolutionService.LocatedCard located : named) {
            Card card = located.card();
            if (located.zone() == Zone.COMMAND) {
                List<Card> commandZone = gameData.playerCommandZones.get(located.ownerId());
                if (commandZone != null && commandZone.remove(card)) {
                    gameData.addCardToHand(located.ownerId(), card);
                    gameLogService.append(gameData, GameLog.textCardText(
                            gameData.playerIdToName.get(located.ownerId()) + " puts ", card,
                            " into their hand from the command zone."));
                }
                continue;
            }
            if (located.zone() == Zone.LIBRARY) {
                List<Card> library = gameData.playerDecks.get(located.ownerId());
                if (library != null && library.remove(card)) {
                    gameData.addCardToHand(located.ownerId(), card);
                    String ownerName = gameData.playerIdToName.get(located.ownerId());
                    // A card a search found or a player looked at without revealing it goes from one hidden zone to
                    // another unseen (CR 400.2).
                    gameLogService.append(gameData, foundUnrevealed(entry, card)
                            ? GameLog.text(ownerName + " puts a card into their hand.")
                            : GameLog.textCardText(ownerName + " puts ", card, " into their hand."));
                }
                continue;
            }
            if (located.zone() == Zone.OUTSIDE_GAME) {
                if (OutsideGameCards.view(gameData, located.ownerId())
                        .removeIf(outside -> outside.getId().equals(card.getId()))) {
                    gameData.spendPlayFromOutsideGame(card.getId());
                    gameData.addCardToHand(located.ownerId(), card);
                    // A card brought in from outside the game is named only where a reveal step of it showed it.
                    gameLogService.append(gameData, revealed(entry, card)
                            ? GameLog.textCardText(gameData.playerIdToName.get(located.ownerId()) + " puts ", card,
                                    " into their hand from outside the game.")
                            : GameLog.text(gameData.playerIdToName.get(located.ownerId())
                                    + " puts a card from outside the game into their hand."));
                }
                continue;
            }
            if (located.zone() != Zone.EXILE) {
                continue;
            }
            ExiledCardEntry exiled = gameData.findExiledCard(card.getId());
            boolean faceDown = exiled != null && exiled.faceDown();
            if (!gameData.removeFromExile(card.getId())) {
                continue;
            }
            UUID ownerId = located.ownerId() != null ? located.ownerId() : entry.getControllerId();
            gameData.addCardToHand(ownerId, card);
            String ownerName = gameData.playerIdToName.get(ownerId);
            // A card exiled face down goes to a hidden zone without being seen (CR 406.3).
            gameLogService.append(gameData, faceDown
                    ? GameLog.text(ownerName + " puts a face-down card from exile into their hand.")
                    : GameLog.textCardText(ownerName + " puts ", card, " into their hand."));
            log.info("Game {} - {} puts {} from exile into their hand", gameData.id, ownerName, card.getName());
        }
        recordPutIntoHand(gameData, entry, named, asInGraveyard);
    }

    /**
     * Records the step as a {@link StepKind#RETURN} step: the cards now in a hand, their owners, each one's hand entry
     * ("discard those cards" of a delayed ability, {@code RegisterDelayedStepTriggerEffect.aboutPutIntoHand}).
     */
    private static void recordPutIntoHand(GameData gameData, StackEntry entry,
                                          List<SubjectResolutionService.LocatedCard> named,
                                          List<LastKnownCardStats> asInGraveyard) {
        List<UUID> cardIds = new ArrayList<>();
        List<UUID> ownerIds = new ArrayList<>();
        List<MovedCard> moved = new ArrayList<>();
        for (SubjectResolutionService.LocatedCard located : named) {
            Card card = located.card();
            UUID ownerId = gameData.playerHands.entrySet().stream()
                    .filter(hand -> hand.getValue().contains(card))
                    .map(Map.Entry::getKey)
                    .findFirst().orElse(null);
            if (ownerId == null || cardIds.contains(card.getId())) {
                continue;
            }
            cardIds.add(card.getId());
            if (!ownerIds.contains(ownerId)) {
                ownerIds.add(ownerId);
            }
            moved.add(new MovedCard(card.getId(), card.getId(), Zone.HAND, ownerId));
        }
        entry.recordStep(StepKind.RETURN, StepOutcome.ofObjects(cardIds, ownerIds, moved)
                .withLastKnownCards(asInGraveyard.stream().filter(known -> cardIds.contains(known.cardId())).toList()));
    }

    /** Whether a reveal step of the resolution showed {@code card}. */
    private static boolean revealed(StackEntry entry, Card card) {
        return entry.getResolutionResults().outcome(StepKind.REVEAL).objectIds().contains(card.getId());
    }

    /** Whether the resolution's library search found {@code card}, or a look saw it, and no reveal step showed it. */
    private static boolean foundUnrevealed(StackEntry entry, Card card) {
        return (entry.getResolutionResults().outcome(StepKind.SEARCH).objectIds().contains(card.getId())
                || entry.getResolutionResults().outcome(StepKind.LOOK).objectIds().contains(card.getId()))
                && !entry.getResolutionResults().outcome(StepKind.REVEAL).objectIds().contains(card.getId());
    }

    /** The named graveyard cards leave as one event, each for its owner's hand (CR 400.3). */
    private void returnFromGraveyards(GameData gameData, List<SubjectResolutionService.LocatedCard> named) {
        graveyardService.beginGraveyardLeaveBatch(gameData);
        try {
            for (SubjectResolutionService.LocatedCard located : named) {
                if (located.zone() != Zone.GRAVEYARD) {
                    continue;
                }
                Card card = located.card();
                UUID ownerId = located.ownerId();
                permanentRemovalService.removeCardFromGraveyardById(gameData, card.getId());
                permanentRemovalService.addCardToHandFromGraveyard(gameData, ownerId, ownerId, card);
                gameLogService.append(gameData, GameLog.textCardText(gameData.playerIdToName.get(ownerId) + " puts ",
                        card, " from their graveyard into their hand."));
            }
        } finally {
            graveyardService.endGraveyardLeaveBatch(gameData);
        }
    }
}
