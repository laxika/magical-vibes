package com.github.laxika.magicalvibes.service.spell;

/**
 * A cast refused because the mana its caster has can't pay its total cost (CR 601.2h). Thrown before anything is paid,
 * so the cast is reversed with nothing changed (CR 734.1) and may be made again once its caster has activated mana
 * abilities (CR 601.2g, {@link CastSessionService}).
 */
public class NotEnoughManaException extends IllegalStateException {

    public NotEnoughManaException(String message) {
        super(message);
    }
}
