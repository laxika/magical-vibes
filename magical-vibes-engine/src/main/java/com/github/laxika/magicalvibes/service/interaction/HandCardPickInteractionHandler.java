package com.github.laxika.magicalvibes.service.interaction;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.input.choice.ChoiceContinuationRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Hands the card chosen from a hand to its context's choice continuation. */
@Component
@RequiredArgsConstructor
public class HandCardPickInteractionHandler implements InteractionHandler<PendingInteraction.HandCardPick> {

    private final ChoiceContinuationRegistry choiceContinuationRegistry;

    @Override
    public Class<PendingInteraction.HandCardPick> handledType() {
        return PendingInteraction.HandCardPick.class;
    }

    @Override
    public Class<? extends InteractionAnswer> answerType() {
        return InteractionAnswer.CardIndexChosen.class;
    }

    @Override
    public void handleAnswer(GameData gameData, Player player, PendingInteraction.HandCardPick interaction,
                             InteractionAnswer answer) {
        choiceContinuationRegistry.completeHandCard(gameData, player, interaction,
                ((InteractionAnswer.CardIndexChosen) answer).cardIndex());
    }
}
