package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.effect.normalfx.VotingSupport;
import com.github.laxika.magicalvibes.service.input.MultiPermanentChoiceHandlerService;
import com.github.laxika.magicalvibes.service.interaction.InteractionHandlerRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Answer to "vote an additional time?", asked while the voter's vote was held: the decision is recorded, the held vote
 * prompt is made the awaited input again (with the voter queued to vote once more when they accepted, CR 701.38d) and
 * the held answer is given to it, so the vote is counted exactly as if it had been answered now. That answer ends
 * itself ({@link Epilogue#NONE}).
 */
@Component
@RequiredArgsConstructor
public class AdditionalVoteContinuation implements ListChoiceContinuation<ChoiceContext.AdditionalVoteChoice> {

    private final VotingSupport votingSupport;
    private final InteractionHandlerRegistry interactionHandlerRegistry;
    private final ChoiceContinuationRegistry choiceContinuationRegistry;
    private final ObjectProvider<MultiPermanentChoiceHandlerService> multiPermanentChoiceHandlerService;

    @Override
    public Set<Class<? extends ChoiceContext.AdditionalVoteChoice>> contextTypes() {
        return Set.of(ChoiceContext.AdditionalVoteChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.AdditionalVoteChoice offer,
                          ListAnswer answer) {
        PendingInteraction heldVote = votingSupport.recordAdditionalVoteDecision(
                gameData, offer, ChoiceContext.AdditionalVoteChoice.VOTE_AGAIN.equals(answer.key()));
        interactionHandlerRegistry.beginWithoutPrompt(gameData, heldVote);
        switch (heldVote) {
            case PendingInteraction.MultiPermanentChoice ignored -> multiPermanentChoiceHandlerService.getObject()
                    .handleMultiplePermanentsChosen(gameData, player, offer.selectedIds());
            case PendingInteraction.ColorChoice vote ->
                    choiceContinuationRegistry.completeList(gameData, player, vote, offer.answer());
            default -> throw new IllegalStateException("Not a vote prompt: " + heldVote);
        }
        return Epilogue.NONE;
    }
}
