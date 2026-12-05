package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.amount.DynamicAmount;

/** A modal choice that is made while a triggered ability is being put on the stack. */
public interface TriggeredModalEffect extends CardEffect {

    ChooseOneEffect choice();

    @Override
    default ChooseOneEffect modesChosenAsItTriggers() {
        return choice();
    }

    /**
     * The most modes that may be chosen ("choose up to that many —"), an amount read as the ability is put on the
     * stack, or {@code null} for the modal's own count.
     */
    default DynamicAmount maximumChoices() {
        return null;
    }

    @Override
    default DynamicAmount maximumModesChosenAsItTriggers() {
        return maximumChoices();
    }

}
