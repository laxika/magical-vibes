package com.github.laxika.magicalvibes.service.effect.normalfx;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.LastKnownCardStats;
import com.github.laxika.magicalvibes.model.LibraryBottomReorderRequest;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleIntoLibraryEffect;
import com.github.laxika.magicalvibes.service.OutsideGameCards;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService;
import com.github.laxika.magicalvibes.service.effect.SubjectResolutionService.LocatedCard;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.library.LibraryShuffleHelper;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import com.github.laxika.magicalvibes.service.GameLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.UUID;

/**
 * Moves the named cards at once and records {@link StepKind#PUT_INTO_LIBRARY} (each card in the library it went to),
 * then each owner orders the ones put into their library; shuffled in, each library is shuffled once and {@link StepKind#SHUFFLE_INTO_LIBRARY} recorded.
 * A card of the planar deck (a planar card revealed from it) goes back into the planar deck. Only a lone card that everybody saw is named in the log (CR 400.2, 401.4, 406.3).
 */
@Component
@RequiredArgsConstructor
public class PutCardsIntoLibraryEffectHandler implements NormalEffectHandlerBean {

    private final SubjectResolutionService subjectResolutionService;
    private final GraveyardService graveyardService;
    private final PermanentRemovalService permanentRemovalService;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;

    @Override
    public Class<? extends CardEffect> handledEffect() {
        return PutCardsIntoLibraryEffect.class;
    }

    @Override
    public void resolve(GameData gameData, StackEntry entry, CardEffect effect) {
        var put = (PutCardsIntoLibraryEffect) effect;
        List<LocatedCard> named = subjectResolutionService.locatedCards(gameData, entry, put, put.cards());
        StepKind kind = put.shuffled() ? StepKind.SHUFFLE_INTO_LIBRARY : StepKind.PUT_INTO_LIBRARY;
        entry.recordStep(kind, StepOutcome.NONE);
        // An illegal target player performs no action, so the cards that are still legal targets stay too (CR 608.2b).
        if (put.alwaysShuffled() != null && put.alwaysShuffled().declaresTarget()
                && subjectResolutionService.players(gameData, entry, put, put.alwaysShuffled()).isEmpty()) {
            return;
        }
        Map<UUID, List<Card>> byOwner = new LinkedHashMap<>();
        Map<UUID, Boolean> publiclyKnown = new LinkedHashMap<>();
        List<UUID> movedIds = new ArrayList<>();
        // The libraries whose cards were only looked at there.
        Set<UUID> backOnTop = new HashSet<>();
        List<UUID> revealedIds = entry.getResolutionResults().outcome(StepKind.REVEAL).objectIds();
        List<UUID> searchedIds = entry.getResolutionResults().outcome(StepKind.SEARCH).objectIds();
        List<UUID> lookedAtIds = entry.getResolutionResults().outcome(StepKind.LOOK).objectIds();
        List<Card> planarCards = new ArrayList<>();
        // "Damage equal to that card's power": a card from a graveyard as it last existed there (CR 608.2h).
        List<LastKnownCardStats> asInGraveyard = gameQueryService.asInGraveyard(gameData, named.stream()
                .filter(located -> located.zone() == Zone.GRAVEYARD).map(LocatedCard::card).toList());
        graveyardService.beginGraveyardLeaveBatch(gameData);
        try {
            for (LocatedCard located : named) {
                Card card = located.card();
                if (located.zone() == Zone.COMMAND) {
                    // A planar card goes back into the planar deck, never leaving the command zone (CR 311.2, 312.2).
                    if (gameData.planechase != null && gameData.planechase.deck
                            .removeIf(inDeck -> inDeck.getId().equals(card.getId()))) {
                        planarCards.add(card);
                        movedIds.add(card.getId());
                    }
                    continue;
                }
                // Revealing or looking at a card doesn't make it leave its library or hand (CR 701.20b, 701.20e); a
                // looked-at card was seen only by the player who looked, a found one that wasn't revealed only by the
                // player who searched (CR 701.23e).
                boolean stillRevealed = located.zone() == Zone.LIBRARY && revealedIds.contains(card.getId());
                boolean stillKnown = located.zone() == Zone.LIBRARY
                        && (lookedAtIds.contains(card.getId()) || searchedIds.contains(card.getId()));
                boolean seen = stillRevealed || located.zone() == Zone.GRAVEYARD
                        || located.zone() == Zone.EXILE && !gameData.isExiledFaceDown(card.getId());
                if (located.zone() == Zone.LIBRARY) {
                    if (!stillRevealed && !stillKnown || !gameData.playerDecks.get(located.ownerId())
                            .removeIf(inLibrary -> inLibrary.getId().equals(card.getId()))) {
                        continue;
                    }
                } else if (located.zone() == Zone.GRAVEYARD) {
                    permanentRemovalService.removeCardFromGraveyardById(gameData, card.getId());
                } else if (located.zone() == Zone.EXILE) {
                    if (!gameData.removeFromExile(card.getId())) {
                        continue;
                    }
                } else if (located.zone() == Zone.OUTSIDE_GAME) {
                    if (!OutsideGameCards.view(gameData, located.ownerId())
                            .removeIf(outside -> outside.getId().equals(card.getId()))) {
                        continue;
                    }
                    gameData.spendPlayFromOutsideGame(card.getId());
                } else if (located.zone() != Zone.HAND || !gameData.playerHands.get(located.ownerId())
                        .removeIf(held -> held.getId().equals(card.getId()))) {
                    continue;
                }
                byOwner.computeIfAbsent(located.ownerId(), ignored -> new ArrayList<>()).add(card);
                if (located.zone() == Zone.LIBRARY && lookedAtIds.contains(card.getId())) {
                    backOnTop.add(located.ownerId());
                }
                publiclyKnown.merge(located.ownerId(), seen, Boolean::logicalAnd);
                movedIds.add(card.getId());
            }
        } finally {
            graveyardService.endGraveyardLeaveBatch(gameData);
        }
        if (put.shuffled()) {
            shuffleIn(gameData, entry, put, byOwner, publiclyKnown);
            return;
        }
        if (!movedIds.isEmpty()) {
            // Each card as it is in the library it went to, so a later step finds it there while it stays (CR 400.7).
            List<MovedCard> whereTheyAre = new ArrayList<>();
            byOwner.forEach((ownerId, cards) -> cards.forEach(card ->
                    whereTheyAre.add(new MovedCard(card.getId(), card.getId(), Zone.LIBRARY, ownerId))));
            entry.recordStep(StepKind.PUT_INTO_LIBRARY,
                    StepOutcome.ofObjects(movedIds, List.copyOf(byOwner.keySet()), whereTheyAre)
                            .withLastKnownCards(asInGraveyard.stream()
                                    .filter(known -> movedIds.contains(known.cardId())).toList()));
        }
        String position = switch (put.cardsAbove()) {
            case 0 -> put.onTop() ? " on top of" : " on the bottom of";
            case 1 -> " second from the top of";
            case 2 -> " third from the top of";
            default -> " " + (put.cardsAbove() + 1) + "th from the top of";
        };
        UUID arrangerId = put.arrangedBy() == null ? null
                : subjectResolutionService.player(gameData, entry, put, put.arrangedBy());
        boolean asked = !planarCards.isEmpty() && intoPlanarDeck(gameData, entry, put, planarCards, position);
        for (Map.Entry<UUID, List<Card>> group : byOwner.entrySet()) {
            UUID ownerId = group.getKey();
            List<Card> cards = group.getValue();
            UUID putterId = arrangerId == null ? ownerId : arrangerId;
            String putter = gameData.playerIdToName.get(putterId);
            String library = putterId.equals(ownerId) ? " their library"
                    : " " + gameData.playerIdToName.get(ownerId) + "'s library";
            if (cards.size() == 1 && publiclyKnown.get(ownerId)) {
                gameLogService.append(gameData, GameLog.textCardText(putter + " puts ", cards.getFirst(),
                        position + library + "."));
            } else {
                gameLogService.append(gameData, GameLog.text(putter + " puts " + cards.size() + " card(s)"
                        + position + library + (put.randomOrder() ? " in a random order." : ".")));
            }
            if (cards.size() == 1 || put.randomOrder() || put.asPicked()) {
                if (put.asPicked()) {
                    Collections.reverse(cards);
                } else {
                    gameData.random.shuffle(cards);
                }
                List<Card> deck = gameData.playerDecks.get(ownerId);
                // On the bottom when the library has too few cards for the position (CR 401.7).
                deck.addAll(put.onTop() ? Math.min(put.cardsAbove(), deck.size()) : deck.size(), cards);
                continue;
            }
            String where = putterId.equals(ownerId) ? "your library" : library.strip();
            String prompt = !put.onTop()
                    ? "Put these cards on the bottom of " + where + " in any order (first chosen will be closest to "
                    + "the top)."
                    : backOnTop.contains(ownerId)
                    ? "Put these cards back on top of " + where + " in any order (top to bottom)."
                    : "Put these cards on top of " + where + " in any order (first chosen will be on top).";
            var reorder = new PendingInteraction.LibraryReorder(
                    putterId, new ArrayList<>(cards), !put.onTop(), ownerId, prompt);
            if (!asked) {
                asked = true;
                interactionHandlerRegistry.begin(gameData, reorder);
            } else if (put.onTop()) {
                gameData.queueInteraction(reorder);
            } else {
                gameData.pendingLibraryBottomReorders.addLast(
                        new LibraryBottomReorderRequest(ownerId, new ArrayList<>(cards)));
            }
        }
    }

    /**
     * Puts the planar deck's cards back into it in the effect's position, the planar controller ordering them
     * ({@code LibraryReorder} of the planar deck, to the bottom); whether a prompt was begun.
     */
    private boolean intoPlanarDeck(GameData gameData, StackEntry entry, PutCardsIntoLibraryEffect put,
                                   List<Card> cards, String position) {
        UUID chooserId = gameData.planechase.controllerId != null ? gameData.planechase.controllerId
                : entry.getControllerId();
        gameLogService.append(gameData, cards.size() == 1
                ? GameLog.textCardText(gameData.playerIdToName.get(chooserId) + " puts ", cards.getFirst(),
                position + " the planar deck.")
                : GameLog.text(gameData.playerIdToName.get(chooserId) + " puts " + cards.size() + " cards" + position
                + " the planar deck" + (put.randomOrder() ? " in a random order." : ".")));
        if (cards.size() == 1 || put.randomOrder() || put.onTop()) {
            List<Card> ordered = new ArrayList<>(cards);
            if (put.randomOrder()) {
                gameData.random.shuffle(ordered);
            }
            gameData.planechase.deck.addAll(put.onTop() ? 0 : gameData.planechase.deck.size(), ordered);
            return false;
        }
        interactionHandlerRegistry.begin(gameData, new PendingInteraction.LibraryReorder(chooserId,
                new ArrayList<>(cards), true, null,
                "Put these cards on the bottom of the planar deck in any order.", 0, false, true));
        return true;
    }

    /**
     * Puts each owner's cards into their library and shuffles it, then the libraries of the players the effect always
     * shuffles that got none (CR 701.24c, 701.24d), each once; records how many each owner shuffled in. When the next
     * effect shuffles the spell itself into its owner's library ("shuffle Serene Remembrance and up to three target
     * cards ... into their owners' libraries", one instruction), that library is left for it, so it is shuffled once.
     */
    private void shuffleIn(GameData gameData, StackEntry entry, PutCardsIntoLibraryEffect put,
                           Map<UUID, List<Card>> byOwner, Map<UUID, Boolean> publiclyKnown) {
        Map<UUID, Integer> shuffledIn = new LinkedHashMap<>();
        UUID leftForTheSpell = nextEffectShufflesTheSpellIn(entry) ? entry.getOwnerId() : null;
        for (Map.Entry<UUID, List<Card>> group : byOwner.entrySet()) {
            UUID ownerId = group.getKey();
            List<Card> cards = group.getValue();
            gameData.playerDecks.get(ownerId).addAll(cards);
            shuffledIn.put(ownerId, cards.size());
            if (ownerId.equals(leftForTheSpell)) {
                entry.getDeferredLibraryShuffleOwnerIds().add(ownerId);
            } else {
                LibraryShuffleHelper.shuffleLibrary(gameData, ownerId);
            }
            String ownerName = gameData.playerIdToName.get(ownerId);
            gameLogService.append(gameData, cards.size() == 1 && publiclyKnown.get(ownerId)
                    ? GameLog.textCardText(ownerName + " shuffles ", cards.getFirst(), " into their library.")
                    : GameLog.text(ownerName + " shuffles " + cards.size() + " card(s) into their library."));
        }
        if (put.alwaysShuffled() != null) {
            for (UUID playerId : subjectResolutionService.players(gameData, entry, put, put.alwaysShuffled())) {
                if (!shuffledIn.containsKey(playerId) && gameData.playerDecks.containsKey(playerId)) {
                    LibraryShuffleHelper.shuffleLibrary(gameData, playerId);
                    gameLogService.append(gameData, GameLog.text(
                            gameData.playerIdToName.get(playerId) + "'s library is shuffled."));
                }
            }
        }
        if (!shuffledIn.isEmpty()) {
            entry.recordStep(StepKind.SHUFFLE_INTO_LIBRARY, StepOutcome.ofAmounts(shuffledIn));
        }
    }

    private static boolean nextEffectShufflesTheSpellIn(StackEntry entry) {
        int next = entry.getResolvingEffectIndex() + 1;
        List<CardEffect> effects = entry.getEffectsToResolve();
        return entry.getResolvingEffectIndex() >= 0 && next < effects.size()
                && effects.get(next) instanceof ShuffleIntoLibraryEffect;
    }
}
