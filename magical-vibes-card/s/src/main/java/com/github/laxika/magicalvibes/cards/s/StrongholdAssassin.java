package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "7ED", collectorNumber = "166")
@CardRegistration(set = "STH", collectorNumber = "71")
@CardRegistration(set = "TPR", collectorNumber = "120")
@CardRegistration(set = "C13", collectorNumber = "93")
public class StrongholdAssassin extends Card {

    public StrongholdAssassin() {
        // {T}, Sacrifice a creature: Destroy target nonblack creature.
        addActivatedAbility(new ActivatedAbility(
                true, null,
                List.of(SacrificePermanentCost.creature(), new DestroyTargetPermanentEffect()),
                "{T}, Sacrifice a creature: Destroy target nonblack creature.",
                new PermanentPredicateTargetFilter(
                        new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentNotPredicate(new PermanentColorInPredicate(Set.of(CardColor.BLACK)))
                        )),
                        "Target must be a nonblack creature"
                )
        ));
    }
}
