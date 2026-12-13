package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourceCardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "202")
public class RescueGirlFirstResponder extends Card {

    public RescueGirlFirstResponder() {
        // {T}: Return another target permanent you control to its owner's hand. Activate only during your turn.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(ReturnToHandEffect.target()),
                "{T}: Return another target permanent you control to its owner's hand. Activate only during your turn.",
                new ControlledPermanentPredicateTargetFilter(
                        new PermanentNotPredicate(new PermanentIsSourceCardPredicate()),
                        "Target must be another permanent you control"),
                null,
                null,
                ActivationTimingRestriction.ONLY_DURING_YOUR_TURN));
    }
}
