package com.github.laxika.magicalvibes.service.interaction;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.input.choice.ChoiceContinuationRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Hands the cards chosen from those offered to their context's choice continuation. */
@Component
@RequiredArgsConstructor
public class CardPickInteractionHandler implements InteractionHandler<PendingInteraction.CardPick> {

    private final ChoiceContinuationRegistry choiceContinuationRegistry;

    @Override
    public Class<PendingInteraction.CardPick> handledType() {
        return PendingInteraction.CardPick.class;
    }

    @Override
    public Class<? extends InteractionAnswer> answerType() {
        return InteractionAnswer.CardsChosen.class;
    }

    @Override
    public void handleAnswer(GameData gameData, Player player, PendingInteraction.CardPick interaction,
                             InteractionAnswer answer) {
        choiceContinuationRegistry.completeCards(gameData, player, interaction,
                ((InteractionAnswer.CardsChosen) answer).cardIds());
    }
}
