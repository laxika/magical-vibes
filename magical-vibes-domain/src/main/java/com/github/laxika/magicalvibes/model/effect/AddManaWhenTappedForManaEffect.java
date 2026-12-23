package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.ManaColor;

/**
 * A tap-for-mana triggered mana ability's "add an additional {C}" (the ability's controller adds it: Crypt Ghast,
 * Leyline of Abundance), "its controller adds an additional {C}" ({@link #ofItsController}: the tapped permanent's
 * controller, as it is on the battlefield, else the player who tapped it: Vernal Bloom, Gauntlet of Might; a player who
 * taps another's land through Piracy is not its controller) or "that player adds an additional {C}"
 * ({@link #ofTappingPlayer}: Chaos Moon). Which permanents count ("you tap a Swamp", "a Forest is tapped", "a creature
 * you control", "this land") is the ability's trigger and its {@code withFilter}.
 *
 * @param color     the color of the mana added
 * @param recipient who adds it
 */
public record AddManaWhenTappedForManaEffect(ManaColor color, Recipient recipient)
        implements TriggeredManaAbilityEffect {

    /** Who adds the additional mana. */
    public enum Recipient {
        /** The ability's controller. */
        CONTROLLER,
        /** The tapped permanent's controller. */
        TAPPED_PERMANENT_CONTROLLER,
        /** The player who tapped the permanent. */
        TAPPING_PLAYER
    }

    /** "Add an additional {C}": the ability's controller adds it. */
    public AddManaWhenTappedForManaEffect(ManaColor color) {
        this(color, Recipient.CONTROLLER);
    }

    /** "Its controller adds an additional {C}": the tapped permanent's controller adds it. */
    public static AddManaWhenTappedForManaEffect ofItsController(ManaColor color) {
        return new AddManaWhenTappedForManaEffect(color, Recipient.TAPPED_PERMANENT_CONTROLLER);
    }

    /** "That player adds an additional {C}": the player who tapped the permanent adds it. */
    public static AddManaWhenTappedForManaEffect ofTappingPlayer(ManaColor color) {
        return new AddManaWhenTappedForManaEffect(color, Recipient.TAPPING_PLAYER);
    }
}
