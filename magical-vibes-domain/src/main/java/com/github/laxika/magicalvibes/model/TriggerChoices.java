package com.github.laxika.magicalvibes.model;

import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * What has been chosen so far for a triggered ability going on the stack, kept on the entry the stack door parked for it
 * as its progress.
 *
 * @param modal       the modes to choose from, with how many are chosen judged as the ability triggered; {@code null}
 *                    when it isn't modal, and once its modes are chosen
 * @param chosenModes the modes chosen so far, in the order chosen
 * @param chooserId   the opponent chosen to choose its target ("any target of an opponent's choice"), or {@code null}
 */
public record TriggerChoices(ChooseOneEffect modal, List<ChooseOneEffect.ChooseOneOption> chosenModes, UUID chooserId)
        implements EntryProgress {

    public static final TriggerChoices NONE = new TriggerChoices(null, List.of(), null);

    public TriggerChoices {
        chosenModes = List.copyOf(chosenModes);
    }

    /** What was chosen so far for {@code trigger}, {@link #NONE} before the first choice. */
    public static TriggerChoices of(StackEntry trigger) {
        TriggerChoices choices = trigger.progress(TriggerChoices.class);
        return choices == null ? NONE : choices;
    }

    /** The choices of an ability whose modes are still to be chosen from {@code modal}. */
    public static TriggerChoices ofModal(ChooseOneEffect modal) {
        return new TriggerChoices(modal, List.of(), null);
    }

    public TriggerChoices withMode(ChooseOneEffect.ChooseOneOption mode) {
        List<ChooseOneEffect.ChooseOneOption> modes = new ArrayList<>(chosenModes);
        modes.add(mode);
        return new TriggerChoices(modal, modes, chooserId);
    }

    /** These choices with every mode chosen. */
    public TriggerChoices withModesDone() {
        return new TriggerChoices(null, chosenModes, chooserId);
    }

    public TriggerChoices withChooser(UUID chooserId) {
        return new TriggerChoices(modal, chosenModes, chooserId);
    }
}
