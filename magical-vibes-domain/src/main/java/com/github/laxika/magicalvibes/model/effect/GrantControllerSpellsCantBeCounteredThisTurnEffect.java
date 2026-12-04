package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * "Spells you control can't be countered this turn" (Veil of Summer, Determined), "creature spells you cast this turn
 * can't be countered" (Domri, Anarch of Bolas): until end of turn, the spells the effect's controller controls that
 * match {@code filter} can't be countered, also those cast before it resolved and still on the stack (Domri's ruling:
 * "no creature spells you cast can be countered during that turn"). A floating effect on the controller (CR 611.2a), so
 * it lasts whatever happens to the source; the spell's restrictions are those of the static
 * {@link ControllerSpellsCantBeCounteredEffect}. A spell or ability that would counter such a spell still resolves and
 * does its other things (both cards' rulings). Read by {@code GameQueryService.isUncounterable}.
 *
 * @param filter   which spells; {@code null} for every spell
 * @param castOnly "spells you cast": only a spell that was cast, not a copy
 */
public record GrantControllerSpellsCantBeCounteredThisTurnEffect(CardPredicate filter, boolean castOnly)
        implements CardEffect {

    /** "Spells you control can't be countered this turn". */
    public GrantControllerSpellsCantBeCounteredThisTurnEffect() {
        this(null, false);
    }

    /** "[Filter] spells you cast this turn can't be countered": cast spells matching {@code filter}, not copies. */
    public static GrantControllerSpellsCantBeCounteredThisTurnEffect cast(CardPredicate filter) {
        return new GrantControllerSpellsCantBeCounteredThisTurnEffect(filter, true);
    }
}
