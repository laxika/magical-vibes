package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.battlefield.DepartureService;
import com.github.laxika.magicalvibes.service.battlefield.PermanentRemovalService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * A dying creature's controller picks which of its competing death replacements applies (CR 616.1): recorded on its
 * departure batch, or recorded for the stopped effect or choice answer that is then completed again.
 */
@Component
@RequiredArgsConstructor
public class DeathExileReplacementContinuation
        implements ListChoiceContinuation<ChoiceContext.DeathExileReplacementChoice> {

    private final DepartureService departureService;
    private final PermanentRemovalService permanentRemovalService;

    @Override
    public Set<Class<? extends ChoiceContext.DeathExileReplacementChoice>> contextTypes() {
        return Set.of(ChoiceContext.DeathExileReplacementChoice.class);
    }

    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.DeathExileReplacementChoice choice,
                          ListAnswer answer) {
        if (choice.inDepartureBatch()) {
            departureService.recordReplacementAnswer(gameData, choice.permanentId(), choice.options(), answer.key());
        } else {
            permanentRemovalService.resolveDeathExileReplacementChoice(gameData, choice, answer.key());
        }
        return Epilogue.DEATH_REPLAY_OR_SBA;
    }
}
