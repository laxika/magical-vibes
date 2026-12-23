package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;

/**
 * Exile this permanent and a permanent you both own and control named {@code partnerName}, then
 * meld them into this card's back face (the meld result). The two-argument constructor retains
 * the creature-partner form used by the original meld cards.
 *
 * <p>Intervening-if ownership/control is checked by the wrapping {@code ConditionalEffect};
 * this effect re-validates at resolution and no-ops if the partner or source is gone / not owned.
 *
 * @param meldCardName the name of the meld card that has this ability: only the two cards of a meld pair can be melded
 *                     (CR 701.42b), so another card that is a copy of it is exiled with the partner and stays there
 *                     (CR 701.42c)
 * @param partnerName  the name of the other card of the meld pair
 */
public record MeldWithNamedCreatureEffect(String meldCardName, String partnerName, PermanentPredicate partnerPredicate,
                                          boolean entersTappedAndAttacking)
        implements CardEffect {

    public MeldWithNamedCreatureEffect(String meldCardName, String partnerName) {
        this(meldCardName, partnerName, new PermanentIsCreaturePredicate(), false);
    }

    public MeldWithNamedCreatureEffect(String meldCardName, String partnerName, PermanentPredicate partnerPredicate) {
        this(meldCardName, partnerName, partnerPredicate, false);
    }
}
