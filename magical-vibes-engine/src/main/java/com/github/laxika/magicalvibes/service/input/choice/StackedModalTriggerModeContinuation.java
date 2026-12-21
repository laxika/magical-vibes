package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.service.trigger.StackedModalTriggerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * The mode announced for a modal ability already on the stack before anyone gets priority (CR 603.3c, 700.2e), by its
 * controller or by the opponent who chooses it: {@link StackedModalTriggerService#applyModeChosen} sets the mode and
 * asks for its target. The prompt lists only the modes that can be chosen, so the registry's key check is the whole
 * validation.
 */
@Component
@RequiredArgsConstructor
public class StackedModalTriggerModeContinuation
        implements ListChoiceContinuation<ChoiceContext.StackedModalTriggerModeChoice> {

    private final StackedModalTriggerService stackedModalTriggerService;

    @Override
    public Set<Class<? extends ChoiceContext.StackedModalTriggerModeChoice>> contextTypes() {
        return Set.of(ChoiceContext.StackedModalTriggerModeChoice.class);
    }

    /** Ends with nothing when the mode's target is asked, else as the default does. */
    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.StackedModalTriggerModeChoice ctx,
            ListAnswer answer) {
        return stackedModalTriggerService.applyModeChosen(gameData, player, answer.key(), ctx)
                ? Epilogue.NONE
                : Epilogue.MAY_THEN_AUTO_PASS;
    }
}
