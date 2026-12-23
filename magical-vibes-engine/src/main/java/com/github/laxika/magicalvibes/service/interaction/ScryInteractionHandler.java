package com.github.laxika.magicalvibes.service.interaction;


import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ClashPlacementState;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.MovedCard;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.rules.ZoneChangeCause;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.MayCastHandlerService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.context.annotation.Lazy;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Handles scry interactions: prompts the deciding player with the looked-at cards and,
 * on answer, validates the top/bottom split and puts the cards back on the library.
 */
@Slf4j
@Component
public class ScryInteractionHandler implements InteractionHandler<PendingInteraction.Scry> {

    private final GameLogService gameLogService;
    private final InputCompletionService inputCompletionService;
    private final MayCastHandlerService mayCastHandlerService;

    @Autowired @Lazy
    private GraveyardService graveyardService;

    @Autowired
    public ScryInteractionHandler(GameLogService gameLogService,
                                  InputCompletionService inputCompletionService,
                                  MayCastHandlerService mayCastHandlerService) {
        this.gameLogService = gameLogService;
        this.inputCompletionService = inputCompletionService;
        this.mayCastHandlerService = mayCastHandlerService;
    }

    /** Backwards-compatible constructor for isolated scry tests without Scrycast support. */
    public ScryInteractionHandler(GameLogService gameLogService,
                                  InputCompletionService inputCompletionService) {
        this(gameLogService, inputCompletionService, null);
    }

    @Override
    public Class<PendingInteraction.Scry> handledType() {
        return PendingInteraction.Scry.class;
    }

    @Override
    public Class<? extends InteractionAnswer> answerType() {
        return InteractionAnswer.ScryOrder.class;
    }

    @Override
    public void handleAnswer(GameData gameData, Player player, PendingInteraction.Scry interaction,
                             InteractionAnswer answer) {
        InteractionAnswer.ScryOrder scryOrder = (InteractionAnswer.ScryOrder) answer;
        List<Integer> topCardOrder = scryOrder.topCardOrder();
        List<Integer> bottomCardOrder = scryOrder.bottomCardOrder();
        Integer scrycastCardIndex = scryOrder.scrycastCardIndex();
        if (!player.getId().equals(interaction.playerId())) {
            throw new IllegalStateException("Not your turn to scry");
        }

        List<Card> scryCards = interaction.cards();
        int count = scryCards.size();

        if (scrycastCardIndex != null && interaction.toGraveyard()) {
            throw new IllegalStateException("Scrycast is not available during surveil");
        }
        // Only the cards the scry offered may be cast: a card something prohibits the player from casting during
        // the resolution isn't offered (CR 608.2g, 601.3).
        if (scrycastCardIndex != null && !interaction.scrycastCardIndices().contains(scrycastCardIndex)) {
            throw new IllegalStateException("Invalid Scrycast card index: " + scrycastCardIndex);
        }

        int cardsToAssign = count - (scrycastCardIndex == null ? 0 : 1);
        if (topCardOrder.size() + bottomCardOrder.size() != cardsToAssign) {
            throw new IllegalStateException("Must assign all " + cardsToAssign + " non-Scrycast cards");
        }

        // Validate indices are a valid permutation of 0..count-1
        Set<Integer> seen = new HashSet<>();
        if (scrycastCardIndex != null) {
            seen.add(scrycastCardIndex);
        }
        for (int idx : topCardOrder) {
            if (idx < 0 || idx >= count) {
                throw new IllegalStateException("Invalid card index: " + idx);
            }
            if (!seen.add(idx)) {
                throw new IllegalStateException("Duplicate card index: " + idx);
            }
        }

        Card scrycastCard = scrycastCardIndex == null ? null : scryCards.get(scrycastCardIndex);
        for (int idx : bottomCardOrder) {
            if (idx < 0 || idx >= count) {
                throw new IllegalStateException("Invalid card index: " + idx);
            }
            if (!seen.add(idx)) {
                throw new IllegalStateException("Duplicate card index: " + idx);
            }
        }

        if (gameData.clashPlacement.active && player.getId().equals(gameData.clashPlacement.currentPlayerId)) {
            recordClashPlacement(gameData, player, scryCards, scrycastCardIndex, bottomCardOrder);
            return;
        }

        UUID libraryOwnerId = interaction.libraryOwnerId();
        List<Card> deck = gameData.playerDecks.get(libraryOwnerId);
        boolean ownLibrary = player.getId().equals(libraryOwnerId);
        String library = ownLibrary
                ? "their library"
                : gameData.playerIdToName.get(libraryOwnerId) + "'s library";

        // Put top cards on top of library in order (first in list = top of library)
        for (int i = topCardOrder.size() - 1; i >= 0; i--) {
            deck.add(0, scryCards.get(topCardOrder.get(i)));
        }

        if (interaction.toGraveyard()) {
            // Surveil: the reject pile goes into the graveyard in the chosen order.
            List<Card> graveyard = gameData.playerGraveyards.get(player.getId());
            List<Card> toGraveyard = new ArrayList<>();
            gameData.rulesEvents.together(() -> {
                for (int idx : bottomCardOrder) {
                    Card card = scryCards.get(idx);
                    ZoneChangeCause previousCause = gameData.rulesEvents.setCause(card.getId(), ZoneChangeCause.SURVEIL);
                    try {
                        if (graveyardService != null) {
                            graveyardService.addCardToGraveyard(gameData, libraryOwnerId, card, Zone.LIBRARY);
                        } else {
                            graveyard.add(card);
                        }
                    } finally {
                        gameData.rulesEvents.restoreCause(card.getId(), previousCause);
                    }
                    toGraveyard.add(card);
                }
            });
            recordCardsKeptOnTop(gameData, deck, topCardOrder.size(), libraryOwnerId);
            recordCardsPutIntoGraveyard(gameData, toGraveyard, libraryOwnerId);
            gameData.surveilled(player.getId());
        } else {
            // Scry: the reject pile goes to the bottom of the library in order.
            for (int idx : bottomCardOrder) {
                deck.add(scryCards.get(idx));
            }
            if (interaction.causesScryTriggers()) {
                gameData.scried(player.getId(), bottomCardOrder.size(), count);
            }
        }

        // Clear awaiting state
        gameData.interaction.clearAwaitingInput();

        if (scrycastCard != null) {
            if (mayCastHandlerService == null) {
                throw new IllegalStateException("Scrycast support is not configured");
            }
            gameLogService.append(gameData, GameLog.textCardText(
                    player.getUsername() + " casts ", scrycastCard, " using scrycast."));
            log.info("Game {} - {} casts {} using scrycast", gameData.id, player.getUsername(),
                    scrycastCard.getName());
            mayCastHandlerService.castRevealedCardWithoutPaying(
                    gameData, player, scrycastCard, libraryOwnerId, null);
            inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
            return;
        }

        String logMsg;
        if (interaction.toGraveyard()) {
            if (bottomCardOrder.isEmpty()) {
                logMsg = player.getUsername() + " keeps " + count + " card(s) on top of " + library + " (surveil).";
            } else if (topCardOrder.isEmpty()) {
                logMsg = player.getUsername() + " puts " + count + " card(s) into their graveyard (surveil).";
            } else {
                logMsg = ownLibrary
                        ? player.getUsername() + " keeps " + topCardOrder.size() + " card(s) on top and puts "
                                + bottomCardOrder.size() + " into their graveyard (surveil)."
                        : player.getUsername() + " keeps " + topCardOrder.size() + " card(s) on top of " + library + " and puts "
                                + bottomCardOrder.size() + " into their graveyard (surveil).";
            }
        } else if (bottomCardOrder.isEmpty()) {
            logMsg = ownLibrary
                    ? player.getUsername() + " puts " + count + " card(s) on top of their library."
                    : player.getUsername() + " puts " + count + " card(s) on top of " + library + ".";
        } else if (topCardOrder.isEmpty()) {
            logMsg = ownLibrary
                    ? player.getUsername() + " puts " + count + " card(s) on the bottom of their library."
                    : player.getUsername() + " puts " + count + " card(s) on the bottom of " + library + ".";
        } else {
            logMsg = ownLibrary
                    ? player.getUsername() + " puts " + topCardOrder.size() + " card(s) on top and "
                            + bottomCardOrder.size() + " on the bottom of their library."
                    : player.getUsername() + " puts " + topCardOrder.size() + " card(s) on top of " + library + " and "
                            + bottomCardOrder.size() + " on the bottom of it.";
        }
        gameLogService.append(gameData, GameLog.text(logMsg));
        String operation = interaction.toGraveyard()
                ? "surveil"
                : interaction.causesScryTriggers() ? "scry" : "fateseal";
        log.info("Game {} - {} {} completed: {} top, {} reject", gameData.id, player.getUsername(),
                operation, topCardOrder.size(), bottomCardOrder.size());

        // Resumes the remaining effects on the same spell/ability (e.g. Foresee: "Scry 4, then draw
        // two cards.") before auto-passing. The hand-rolled version this replaced auto-passed even
        // when those resumed effects had opened a new prompt.
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * A clash placement only records the decision: the card stays on top of the library until every
     * clashing player has decided, then {@code PlaceClashCardsEffectHandler} moves them together
     * (CR 701.30c).
     */
    private void recordClashPlacement(GameData gameData, Player player, List<Card> cards,
                                      Integer scrycastCardIndex, List<Integer> bottomCardOrder) {
        if (scrycastCardIndex != null) {
            throw new IllegalStateException("Scrycast is not available when placing a clashed card");
        }
        gameData.clashPlacement.placements.add(new ClashPlacementState.Placement(
                player.getId(), cards.getFirst().getId(), !bottomCardOrder.isEmpty()));
        gameData.clashPlacement.currentPlayerId = null;
        gameData.interaction.clearAwaitingInput();
        inputCompletionService.processMayAbilitiesThenAutoPass(gameData);
    }

    /**
     * The surveil step's result (CR 701.25a): the cards put back on top of the library, now its top {@code keptOnTop}
     * cards, which "for each card you put on top of your library" counts ({@code AmountThisWay(PUT_INTO_LIBRARY)}).
     */
    /**
     * The cards a surveil put into the graveyard, as the resolving entry's {@link StepKind#PUT_INTO_GRAVEYARD} step:
     * "if you put a card … into your graveyard this way, put that card into your hand" (Enlightened Confidant).
     */
    private void recordCardsPutIntoGraveyard(GameData gameData, List<Card> cards, UUID ownerId) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        if (entry == null) {
            return;
        }
        List<UUID> cardIds = cards.stream().map(Card::getId).toList();
        entry.recordStep(StepKind.PUT_INTO_GRAVEYARD, StepOutcome.ofObjects(cardIds,
                cardIds.isEmpty() ? List.of() : List.of(ownerId),
                cards.stream().map(card -> new MovedCard(card.getId(), card.getId(), Zone.GRAVEYARD, ownerId)).toList()));
    }

    private void recordCardsKeptOnTop(GameData gameData, List<Card> deck, int keptOnTop, UUID libraryOwnerId) {
        StackEntry entry = gameData.pendingEffectResolutionEntry;
        if (entry == null) {
            return;
        }
        List<UUID> cardIds = deck.subList(0, keptOnTop).stream().map(Card::getId).toList();
        entry.recordStep(StepKind.PUT_INTO_LIBRARY, StepOutcome.ofObjects(cardIds,
                cardIds.isEmpty() ? List.of() : List.of(libraryOwnerId)));
    }
}
