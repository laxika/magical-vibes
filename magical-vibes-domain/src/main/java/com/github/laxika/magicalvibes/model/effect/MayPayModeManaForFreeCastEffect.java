package com.github.laxika.magicalvibes.model.effect;

import com.github.laxika.magicalvibes.model.ChoiceContext;

/**
 * Marker for the payment of the mana a free-cast modal spell's chosen modes cost (spree, tiered, escalate: additional
 * costs, so still paid, CR 702.172a, 702.183a, 702.120a), offered when the caster's pool can't pay it but their mana
 * abilities could, during which they may be activated (CR 601.2g). The pending ability's target card is the card being
 * cast; paid, {@code modeChoice}, the cast flow's mode choice ({@link ChoiceContext.ExileFreeCastModeChoice},
 * {@link ChoiceContext.LibraryCastModeChoice}), is completed again with {@code chosenLabel}, and not paid, the card
 * isn't cast.
 */
public record MayPayModeManaForFreeCastEffect(ChoiceContext modeChoice, String chosenLabel)
        implements CardEffect {

    public MayPayModeManaForFreeCastEffect {
        java.util.Objects.requireNonNull(modeChoice, "modeChoice");
    }
}
