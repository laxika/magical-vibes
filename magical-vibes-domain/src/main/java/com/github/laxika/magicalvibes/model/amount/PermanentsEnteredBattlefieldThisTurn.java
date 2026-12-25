package com.github.laxika.magicalvibes.model.amount;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;

/**
 * The number of matching permanents that entered under players in the given scope this turn.
 *
 * @param stillOnBattlefield whether only those still on the battlefield under such a player are counted ("creatures you
 *                           control that entered this turn", Tromell, Seymour's Butler)
 * @param another            whether the source's own entry is left out ("another creature entered"): its latest one, an
 *                           earlier entry of its card this turn having been another object's (CR 400.7)
 */
public record PermanentsEnteredBattlefieldThisTurn(CardPredicate filter, CountScope scope,
                                                   boolean stillOnBattlefield, boolean another)
        implements DynamicAmount {

    public PermanentsEnteredBattlefieldThisTurn(CardPredicate filter, CountScope scope, boolean stillOnBattlefield) {
        this(filter, scope, stillOnBattlefield, false);
    }

    public PermanentsEnteredBattlefieldThisTurn(CardPredicate filter, CountScope scope) {
        this(filter, scope, false);
    }
}
