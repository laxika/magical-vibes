package com.github.laxika.magicalvibes.service.trigger;

import com.github.laxika.magicalvibes.model.StackEntry;
import com.github.laxika.magicalvibes.model.TriggerChoices;
import com.github.laxika.magicalvibes.model.effect.CardEffect;

/** What a player is asked next for a triggered ability going on the stack. */
public enum TriggerChoiceKind {
    /** One of its modes (CR 603.3c). */
    MODE,
    /** Which opponent chooses its target ("any target of an opponent's choice"). */
    CHOOSER,
    /** Its target, or the targets of its one target group (CR 603.3d). */
    TARGET;

    /** What is asked next for {@code trigger}, a parked triggered ability, after what was chosen for it so far. */
    public static TriggerChoiceKind of(StackEntry trigger) {
        TriggerChoices choices = TriggerChoices.of(trigger);
        if (choices.modal() != null) {
            return MODE;
        }
        return choices.chooserId() == null
                && trigger.getEffectsToResolve().stream().filter(effect -> !effect.targetsChosenByReflexiveAbility())
                .anyMatch(CardEffect::targetChosenByAnOpponent) ? CHOOSER : TARGET;
    }
}
