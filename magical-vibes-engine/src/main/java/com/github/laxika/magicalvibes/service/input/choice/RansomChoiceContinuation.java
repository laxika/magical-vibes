package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.service.input.MayAbilityHandlerService;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * The payer of an "unless" effect picks which of the ransom's alternatives they pay, or none (CR 118.12a). The pick is
 * the answer to that alternative's own yes/no question: it is put first among those the waiting entry's
 * {@code UnlessAnswer} offers and answered as that question is, which pays it and goes on with the resolution.
 */
@Component
@RequiredArgsConstructor
public class RansomChoiceContinuation implements ListChoiceContinuation<ChoiceContext.RansomChoice> {

    private final ObjectProvider<MayAbilityHandlerService> mayAbilityHandlerService;

    @Override
    public Set<Class<? extends ChoiceContext.RansomChoice>> contextTypes() {
        return Set.of(ChoiceContext.RansomChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.RansomChoice context, ListAnswer answer) {
        // The index the resolution resumes at already says the effect runs again. Cleared before the payment, which may
        // set it for a pause of its own; left set, it would make the next effect that asks something repeat forever.
        gameData.rerunCurrentEffectAfterInteraction = false;
        ChoiceContext.RansomChoice.Alternative chosen = context.alternatives().stream()
                .filter(way -> way.key().equals(answer.key()))
                .findFirst().orElse(null);
        if (chosen != null) {
            StackEntry entry = gameData.pendingEffectResolutionEntry;
            entry.setUnlessAnswer(entry.unlessAnswer(gameData.pendingEffectResolutionIndex).choosing(chosen.place()));
        }
        mayAbilityHandlerService.getObject().completeResolutionTimeMayChoiceAgain(gameData, player, chosen != null,
                chosen != null ? chosen.question() : context.alternatives().getFirst().question());
        return Epilogue.NONE;
    }
}
