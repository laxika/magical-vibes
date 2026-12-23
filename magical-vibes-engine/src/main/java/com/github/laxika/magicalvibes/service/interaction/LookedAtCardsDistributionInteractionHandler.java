package com.github.laxika.magicalvibes.service.interaction;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.GameLog;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.StepOutcome;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.LookDestination;
import com.github.laxika.magicalvibes.service.GameLogService;
import com.github.laxika.magicalvibes.service.exile.ExileService;
import com.github.laxika.magicalvibes.service.graveyard.GraveyardService;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Answers a {@link PendingInteraction.LookedAtCardsDistribution} ("put one of them into your hand, one on top of your
 * library, and one on the bottom"): the answer names the card for each destination, every looked-at card once, and
 * {@link #distribute} puts each card there. An exiled card is added to the resolution's {@link StepKind#EXILE} step,
 * which {@code LookAtTopCardsDistributeEffectHandler} began, so a later step reads it ("you may play the exiled card
 * this turn").
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LookedAtCardsDistributionInteractionHandler
        implements InteractionHandler<PendingInteraction.LookedAtCardsDistribution> {

    private final GameLogService gameLogService;
    private final ExileService exileService;
    private final InputCompletionService inputCompletionService;

    @Autowired @Lazy
    private GraveyardService graveyardService;

    @Override
    public Class<PendingInteraction.LookedAtCardsDistribution> handledType() {
        return PendingInteraction.LookedAtCardsDistribution.class;
    }

    @Override
    public Class<? extends InteractionAnswer> answerType() {
        return InteractionAnswer.CardDistribution.class;
    }

    @Override
    public void handleAnswer(GameData gameData, Player player, PendingInteraction.LookedAtCardsDistribution interaction,
                             InteractionAnswer answer) {
        if (!player.getId().equals(interaction.playerId())) {
            throw new IllegalStateException("Not your turn to choose");
        }
        List<Integer> cardIndices = ((InteractionAnswer.CardDistribution) answer).cardIndices();
        List<Card> cards = interaction.cards();
        if (cardIndices == null || cardIndices.size() != cards.size()) {
            throw new IllegalStateException("Name one card for each of the " + cards.size() + " destinations");
        }
        Set<Integer> seen = new HashSet<>();
        List<Card> cardsInDestinationOrder = new ArrayList<>(cards.size());
        for (Integer index : cardIndices) {
            if (index == null || index < 0 || index >= cards.size()) {
                throw new IllegalStateException("Invalid card index: " + index);
            }
            if (!seen.add(index)) {
                throw new IllegalStateException("Each card goes to one destination");
            }
            cardsInDestinationOrder.add(cards.get(index));
        }

        gameData.interaction.clearAwaitingInput();
        distribute(gameData, player.getId(), cardsInDestinationOrder, interaction.destinations(),
                gameData.pendingEffectResolutionEntry);
        log.info("Game {} - {} completed a looked-at cards distribution", gameData.id, player.getUsername());

        // The distribution is one effect among possibly several on the same spell, so the shared
        // epilogue must resume the entry parked in pendingEffectResolutionEntry rather than going
        // straight to auto-pass. Even when the distribution is the last effect the resume is
        // load-bearing: draining the parked entry is what clears deferPlayerLossCheck, so skipping
        // it suppresses the 0-life state-based action for the rest of the game.
        inputCompletionService.processMayAbilitiesThenAutoPassPreservingPriority(gameData);
    }

    /**
     * Puts {@code cards.get(i)} into {@code destinations.get(i)} for each looked-at card of {@code playerId}'s library,
     * logging the distribution without naming a card; an exiled card is added to {@code entry}'s
     * {@link StepKind#EXILE} step.
     */
    public void distribute(GameData gameData, UUID playerId, List<Card> cards, List<LookDestination> destinations,
                           StackEntry entry) {
        List<Card> deck = gameData.playerDecks.get(playerId);
        List<String> placements = new ArrayList<>(cards.size());
        gameData.rulesEvents.together(() -> {
            for (int i = 0; i < cards.size(); i++) {
                Card card = cards.get(i);
                switch (destinations.get(i)) {
                    case HAND -> {
                        gameData.addCardToHand(playerId, card);
                        placements.add("into their hand");
                    }
                    case TOP_OF_LIBRARY -> {
                        deck.add(0, card);
                        placements.add("on top of their library");
                    }
                    case BOTTOM_OF_LIBRARY -> {
                        deck.add(card);
                        placements.add("on the bottom of their library");
                    }
                    case GRAVEYARD -> {
                        graveyardService.addCardToGraveyard(gameData, playerId, card, Zone.LIBRARY);
                        placements.add("into their graveyard");
                    }
                    case EXILE -> {
                        exileService.exileCard(gameData, playerId, card);
                        if (entry != null) {
                            entry.addToStep(StepKind.EXILE,
                                    StepOutcome.ofObjects(List.of(card.getId()), List.of(playerId)));
                        }
                        placements.add("into exile");
                    }
                    default -> throw new IllegalStateException("Unsupported distribution destination: "
                            + destinations.get(i));
                }
            }
        });
        gameLogService.append(gameData, GameLog.text(gameData.playerIdToName.get(playerId) + " puts "
                + describe(placements) + "."));
    }

    private static String describe(List<String> placements) {
        if (placements.size() == 1) {
            return "the card " + placements.getFirst();
        }
        StringBuilder text = new StringBuilder("one card ").append(placements.getFirst());
        for (int i = 1; i < placements.size(); i++) {
            boolean last = i == placements.size() - 1;
            text.append(placements.size() > 2 ? ", " : " ").append(last ? "and " : "")
                    .append("one ").append(placements.get(i));
        }
        return text.toString();
    }
}
