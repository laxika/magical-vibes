package com.github.laxika.magicalvibes.service.interaction;

import com.github.laxika.magicalvibes.service.effect.cost.ResolutionCostPaymentService;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.battlefield.GameQueryService;
import com.github.laxika.magicalvibes.service.effect.normalfx.LifeSupport;
import com.github.laxika.magicalvibes.service.effect.normalfx.SylvanLibraryDrawEffectHandler;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import com.github.laxika.magicalvibes.service.input.PermanentChoiceHandlerService;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Handles Sylvan Library's {@link PendingInteraction.SylvanLibraryChoice}: the player selects up to
 * {@code resolveCount} of their cards drawn this turn to put on top of their library; for each of
 * the remaining resolved cards they pay 4 life (forced to top a card instead when they cannot
 * afford it). Card views are re-derived from the player's current hand at prompt time. Paying life is losing it
 * (CR 119.4), so the Lich's Duel Mastery sacrifices the payments would cause once its shields are gone have their
 * death replacements chosen before any card moves (CR 616.1), and the answer is completed again.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SylvanLibraryChoiceInteractionHandler
        implements InteractionHandler<PendingInteraction.SylvanLibraryChoice> {

    private static final int LIFE_PER_CARD = SylvanLibraryDrawEffectHandler.LIFE_PER_CARD;

    private final GameLogService gameLogService;
    private final GameQueryService gameQueryService;
    private final LifeSupport lifeSupport;
    private final InputCompletionService inputCompletionService;
    private final ObjectProvider<PermanentChoiceHandlerService> permanentChoiceHandlerServiceProvider;

    @Override
    public Class<PendingInteraction.SylvanLibraryChoice> handledType() {
        return PendingInteraction.SylvanLibraryChoice.class;
    }

    @Override
    public Class<? extends InteractionAnswer> answerType() {
        return InteractionAnswer.CardsChosen.class;
    }

    @Override
    public void handleAnswer(GameData gameData, Player player, PendingInteraction.SylvanLibraryChoice interaction,
                             InteractionAnswer answer) {
        if (!player.getId().equals(interaction.playerId())) {
            throw new IllegalStateException("Not your choice to make");
        }

        UUID playerId = interaction.playerId();
        String playerName = gameData.playerIdToName.get(playerId);
        List<UUID> chosenIds = ((InteractionAnswer.CardsChosen) answer).cardIds();
        if (chosenIds == null) {
            chosenIds = List.of();
        }

        if (new HashSet<>(chosenIds).size() != chosenIds.size()
                || !interaction.drawnThisTurnCardIds().containsAll(chosenIds)) {
            throw new IllegalStateException("Choose different cards drawn this turn");
        }
        if (chosenIds.size() < interaction.minimumToTop() || chosenIds.size() > interaction.resolveCount()) {
            throw new IllegalStateException("Choose " + interaction.minimumToTop() + " to "
                    + interaction.resolveCount() + " cards to put on top of your library");
        }
        List<UUID> toppedIds = List.copyOf(chosenIds);

        gameData.interaction.clearAwaitingInput();

        int payments = interaction.resolveCount() - toppedIds.size();
        boolean canPay = ResolutionCostPaymentService.canPayLife(gameQueryService, gameData, playerId, LIFE_PER_CARD);
        if (permanentChoiceHandlerServiceProvider.getObject().runAskingDeathReplacementsFirst(gameData, () -> {
            lifeSupport.askBeforeRepeatedLifeLossesThatFollowAChange(
                    gameData, playerId, LIFE_PER_CARD, canPay ? payments : 0);
            topAndPay(gameData, interaction, toppedIds);
        }, new GameData.InteractionAnswerReplay(player, interaction, answer))) {
            return;
        }

        log.info("Game {} - Sylvan Library: {} put {} card(s) on top, resolved {} total",
                gameData.id, playerName, toppedIds.size(), interaction.resolveCount());

        // The forced-top fallback and the 4-life payments can end the game, and the resumed
        // resolution may queue a may ability — both handled by the shared epilogue.
        inputCompletionService.finish(gameData);
    }

    private void topAndPay(GameData gameData, PendingInteraction.SylvanLibraryChoice interaction,
                           List<UUID> toppedIds) {
        UUID playerId = interaction.playerId();
        String playerName = gameData.playerIdToName.get(playerId);
        List<Card> hand = gameData.playerHands.get(playerId);
        List<Card> deck = gameData.playerDecks.get(playerId);

        // Put the chosen cards on top of the library (first chosen ends up nearest the top).
        List<Card> topped = new ArrayList<>();
        for (UUID id : toppedIds) {
            Card card = removeFromHand(hand, id);
            if (card != null) {
                topped.add(card);
            }
        }
        for (int i = topped.size() - 1; i >= 0; i--) {
            deck.addFirst(topped.get(i));
        }
        for (Card card : topped) {
            gameLogService.append(gameData,
                    GameLog.textCardText(playerName + " puts ", card, " on top of their library (Sylvan Library)."));
        }

        // Pay 4 life for each remaining resolved card. A payment that costs more life than it takes can leave too little
        // for the next one: that card goes on top instead.
        int remaining = interaction.resolveCount() - topped.size();
        for (int i = 0; i < remaining; i++) {
            if (ResolutionCostPaymentService.canPayLife(gameQueryService, gameData, playerId, LIFE_PER_CARD)) {
                lifeSupport.applyLifePayment(gameData, playerId, LIFE_PER_CARD, "Sylvan Library");
            } else {
                Card forced = takeNextEligible(hand, interaction.drawnThisTurnCardIds());
                if (forced != null) {
                    deck.addFirst(forced);
                    gameLogService.append(gameData, GameLog.textCardText(playerName + " can't pay 4 life and puts ", forced, " on top of their library (Sylvan Library)."));
                }
            }
        }
    }

    private static Card removeFromHand(List<Card> hand, UUID id) {
        if (hand == null) {
            return null;
        }
        Card found = hand.stream().filter(c -> c.getId().equals(id)).findFirst().orElse(null);
        if (found != null) {
            hand.remove(found);
        }
        return found;
    }

    /** Removes and returns the next drawn-this-turn card still in hand (for the forced-top fallback). */
    private static Card takeNextEligible(List<Card> hand, List<UUID> drawnThisTurnCardIds) {
        if (hand == null) {
            return null;
        }
        for (UUID id : drawnThisTurnCardIds) {
            Card found = hand.stream().filter(c -> c.getId().equals(id)).findFirst().orElse(null);
            if (found != null) {
                hand.remove(found);
                return found;
            }
        }
        return null;
    }
}
