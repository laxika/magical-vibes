package com.github.laxika.magicalvibes.service.interaction;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.PlayersAsked;
import com.github.laxika.magicalvibes.service.input.InputCompletionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Takes a life bid ({@link PendingInteraction.LifeBidChoice}): the number is that player's answer to the parked bid step
 * ({@link PlayersAsked}) and the parked resolution resumes, resolving the step ({@code BidLifeEffectHandler}) again to
 * ask the next bidder or end the bidding.
 */
@Component
@RequiredArgsConstructor
public class LifeBidChoiceInteractionHandler implements InteractionHandler<PendingInteraction.LifeBidChoice> {

    private final InputCompletionService inputCompletionService;

    @Override
    public Class<PendingInteraction.LifeBidChoice> handledType() {
        return PendingInteraction.LifeBidChoice.class;
    }

    @Override
    public Class<? extends InteractionAnswer> answerType() {
        return InteractionAnswer.NumberChosen.class;
    }

    @Override
    public void handleAnswer(GameData gameData, Player player, PendingInteraction.LifeBidChoice interaction,
                             InteractionAnswer answer) {
        int chosenValue = ((InteractionAnswer.NumberChosen) answer).value();
        if (!player.getId().equals(interaction.playerId())) {
            throw new IllegalStateException("Not your turn to bid");
        }
        if (chosenValue < 0 || chosenValue > interaction.maxBid()) {
            throw new IllegalArgumentException("Bid must be between 0 and " + interaction.maxBid());
        }

        if (!gameData.answerPlayersAsked(new PlayersAsked.Number(player.getId(), chosenValue))) {
            throw new IllegalStateException("No bidding is waiting for this player's bid");
        }
        gameData.interaction.clearAwaitingInput();
        inputCompletionService.finish(gameData);
    }
}
