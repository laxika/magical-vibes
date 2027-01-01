package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/** The owner of a suspended card picks the face they play it as: playing it so is the next step of the resolution. */
@Component
public class SuspendedCardFaceContinuation implements ListChoiceContinuation<ChoiceContext.SuspendedCardFaceChoice> {

    @Override
    public Set<Class<? extends ChoiceContext.SuspendedCardFaceChoice>> contextTypes() {
        return Set.of(ChoiceContext.SuspendedCardFaceChoice.class);
    }

    @Override
    public void validate(GameData gameData, Player player, ChoiceContext.SuspendedCardFaceChoice choice,
                         ListAnswer answer) {
        if (!choice.faces().containsKey(answer.key())) {
            throw new IllegalArgumentException("Invalid choice: " + answer.key());
        }
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.SuspendedCardFaceChoice choice,
                          ListAnswer answer) {
        gameData.pendingEffectResolutionEntry.insertEffectsToResolve(gameData.pendingEffectResolutionIndex,
                List.of(choice.play().as(choice.faces().get(answer.key()))));
        return Epilogue.FINISH;
    }
}
