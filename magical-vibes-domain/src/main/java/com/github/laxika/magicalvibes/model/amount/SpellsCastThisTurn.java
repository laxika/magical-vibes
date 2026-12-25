package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * The number of matching spells the players in scope cast this turn. A copy put onto the stack was never cast (CR
 * 707.10) and isn't counted.
 *
 * @param filter  what each spell was as it became cast, or {@code null} for any spell
 * @param another whether the source's own spell is left out ("another spell", "each other spell"): the spell the source
 *                is, or the one that became the source permanent. A card cast again after it changed zones is another
 *                object (CR 400.7), so its earlier casts are counted
 * @param from    the zone of their own the spells were cast from ("from your hand"), or {@code null} for anywhere
 */
public record SpellsCastThisTurn(CardPredicate filter, CountScope scope, boolean another, Zone from)
        implements DynamicAmount {

    public SpellsCastThisTurn(CardPredicate filter, CountScope scope, boolean another) {
        this(filter, scope, another, null);
    }

    public SpellsCastThisTurn(CardPredicate filter, CountScope scope) {
        this(filter, scope, false);
    }

    public SpellsCastThisTurn(CountScope scope) {
        this(null, scope);
    }
}
