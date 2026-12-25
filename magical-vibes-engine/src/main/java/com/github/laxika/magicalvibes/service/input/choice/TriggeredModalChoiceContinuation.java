package com.github.laxika.magicalvibes.service.input.choice;

import com.github.laxika.magicalvibes.model.ChoiceContext;
import com.github.laxika.magicalvibes.model.GameData;
import com.github.laxika.magicalvibes.model.Player;
import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TriggerChoices;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.service.trigger.TriggerChoiceService;
import com.github.laxika.magicalvibes.service.trigger.TriggerTargetLegality;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * The modes of a modal triggered ability, chosen one at a time as it goes on the stack (CR 603.3c): each pick asks for
 * the next until the ability has as many modes as it may, or "Done" ends a variable count; the targets of the chosen
 * modes are asked next.
 */
@Component
@RequiredArgsConstructor
public class TriggeredModalChoiceContinuation implements ListChoiceContinuation<ChoiceContext.TriggeredModalChoice> {

    private final TriggerChoiceService triggerChoiceService;
    private final TriggerTargetLegality triggerTargetLegality;

    @Override
    public Set<Class<? extends ChoiceContext.TriggeredModalChoice>> contextTypes() {
        return Set.of(ChoiceContext.TriggeredModalChoice.class);
    }

    /**
     * Refuses "no mode" once a mode is chosen or for a mandatory ability, "Done" before the required count, and a mode
     * that has no legal target now or was already chosen (CR 603.3c, 700.2d): the board may have changed since the
     * prompt listed it.
     */
    @Override
    public void validate(GameData gameData, Player player, ChoiceContext.TriggeredModalChoice ctx,
            ListAnswer answer) {
        String chosenLabel = answer.key();
        StackEntry trigger = ctx.triggerRecord();
        TriggerChoices choices = TriggerChoices.of(trigger);
        ChooseOneEffect modal = choices.modal();
        if (ChooseOneEffect.NO_MODE_LABEL.equals(chosenLabel)) {
            if (!modal.optional() || !choices.chosenModes().isEmpty()) {
                throw new IllegalArgumentException("Invalid mode: " + chosenLabel);
            }
            return;
        }
        if (ChooseOneEffect.FINISH_MODE_SELECTION.equals(chosenLabel)) {
            if (!modal.variableModeCount() || choices.chosenModes().size() < modal.choicesRequired()) {
                throw new IllegalArgumentException("Invalid mode: " + chosenLabel);
            }
            return;
        }
        ChooseOneEffect.ChooseOneOption chosen = optionLabelled(modal, chosenLabel);
        if (!triggerTargetLegality.hasLegalMode(gameData, trigger, chosen)) {
            throw new IllegalArgumentException("Mode has no legal target: " + chosenLabel);
        }
        if (!triggerChoiceService.legalModes(gameData, trigger).contains(chosen)) {
            throw new IllegalArgumentException("Mode already chosen: " + chosenLabel);
        }
    }

    /** Ends with the ability waiting for its next choice, on the stack, or removed when no mode was chosen. */
    @Override
    public Epilogue apply(GameData gameData, Player player, ChoiceContext.TriggeredModalChoice ctx,
            ListAnswer answer) {
        String chosenLabel = answer.key();
        StackEntry trigger = ctx.triggerRecord();
        if (ChooseOneEffect.FINISH_MODE_SELECTION.equals(chosenLabel)) {
            triggerChoiceService.finishModes(gameData, player, trigger);
        } else if (!ChooseOneEffect.NO_MODE_LABEL.equals(chosenLabel)) {
            triggerChoiceService.chooseMode(gameData, player, trigger,
                    optionLabelled(TriggerChoices.of(trigger).modal(), chosenLabel));
        }
        return Epilogue.FINISH;
    }

    private static ChooseOneEffect.ChooseOneOption optionLabelled(ChooseOneEffect modal, String label) {
        return modal.options().stream()
                .filter(option -> option.label().equals(label))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid mode: " + label));
    }
}
