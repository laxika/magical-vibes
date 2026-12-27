package com.github.laxika.magicalvibes.model.filter;

/**
 * Matches a permanent tied for the greatest mana value among the permanents its controller controls that match
 * {@code among}, lands included when {@code among} is {@code null} ("a nonland permanent they control with the
 * greatest mana value among permanents they control" is this with a nonland filter, Dispersal; "a creature with the
 * greatest mana value among creatures they control" is this among creatures, with a creature filter, Summon: Valefor).
 * A permanent with {X} in its mana cost counts X as 0.
 *
 * @param among which of the controller's permanents are compared; {@code null} for all of them
 */
public record PermanentHasGreatestManaValueAmongControllerPermanentsPredicate(PermanentPredicate among)
        implements PermanentManaValuePredicate {

    /** Among all the permanents its controller controls. */
    public PermanentHasGreatestManaValueAmongControllerPermanentsPredicate() {
        this(null);
    }
}
