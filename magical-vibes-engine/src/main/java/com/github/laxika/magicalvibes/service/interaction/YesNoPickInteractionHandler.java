package com.github.laxika.magicalvibes.service.interaction;

import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.PendingInteraction;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.input.choice.ChoiceContinuationRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Hands the answer to a {@link PendingInteraction.YesNoPick} to the continuation of its context. */
@Component
@RequiredArgsConstructor
public class YesNoPickInteractionHandler implements InteractionHandler<PendingInteraction.YesNoPick> {

    private final ChoiceContinuationRegistry choiceContinuationRegistry;

    @Override
    public Class<PendingInteraction.YesNoPick> handledType() {
        return PendingInteraction.YesNoPick.class;
    }

    @Override
    public Class<? extends InteractionAnswer> answerType() {
        return InteractionAnswer.MayAbilityChosen.class;
    }

    @Override
    public void handleAnswer(GameData gameData, Player player, PendingInteraction.YesNoPick interaction,
                             InteractionAnswer answer) {
        choiceContinuationRegistry.completeYesNo(gameData, player, interaction,
                ((InteractionAnswer.MayAbilityChosen) answer).accepted());
    }
}
