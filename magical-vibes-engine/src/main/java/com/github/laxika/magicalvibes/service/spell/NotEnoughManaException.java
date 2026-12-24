package com.github.laxika.magicalvibes.service.spell;

import com.github.laxika.magicalvibes.model.ManaDue;

/**
 * A cast refused because the mana its caster has can't pay its total cost (CR 601.2h). Thrown before anything is paid,
 * so the cast is reversed with nothing changed (CR 734.1) and may be made again once its caster has activated mana
 * abilities (CR 601.2g, {@link CastSessionService}).
 */
public class NotEnoughManaException extends IllegalStateException {

    private final transient ManaDue manaDue;

    public NotEnoughManaException(String message) {
        this(message, null);
    }

    /** One for a cast whose total cost takes {@code manaDue}. */
    public NotEnoughManaException(String message, ManaDue manaDue) {
        super(message);
        this.manaDue = manaDue;
    }

    /** The mana the total cost takes, {@code null} when what refused it didn't work it out. */
    public ManaDue manaDue() {
        return manaDue;
    }
}
