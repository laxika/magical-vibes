package com.github.laxika.magicalvibes.service.input;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.input.choice.ChoiceContinuationRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Takes a player's answer to a multi-permanent choice, where they select zero or more of the offered permanents,
 * players or cards: every answer goes through its context's choice continuation ({@link ChoiceContinuationRegistry}),
 * which checks, clears, applies and ends it.
 */
@Service
@RequiredArgsConstructor
public class MultiPermanentChoiceHandlerService {

    private final ChoiceContinuationRegistry choiceContinuationRegistry;

    /**
     * Completes {@code permanentIds} (none when {@code null}) as {@code player}'s answer to the awaited
     * multi-permanent choice.
     *
     * @throws IllegalStateException when no multi-permanent choice is awaited, or the answer is refused
     */
    public void handleMultiplePermanentsChosen(GameData gameData, Player player, List<UUID> permanentIds) {
        PendingInteraction.MultiPermanentChoice multiPermanentChoice =
                gameData.interaction.activeInteraction(PendingInteraction.MultiPermanentChoice.class);
        if (multiPermanentChoice == null) {
            throw new IllegalStateException("Not awaiting multi-permanent choice");
        }
        choiceContinuationRegistry.completeMultiPermanent(gameData, player, multiPermanentChoice,
                permanentIds == null ? List.of() : permanentIds);
    }
}
