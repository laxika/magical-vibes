package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "INR", collectorNumber = "106")
@CardRegistration(set = "FDN", collectorNumber = "172")
@CardRegistration(set = "MID", collectorNumber = "99")
@CardRegistration(set = "DBL", collectorNumber = "99")
public class EatenAlive extends Card {

    public EatenAlive() {
        // As an additional cost to cast this spell, sacrifice a creature or pay {3}{B}.
        // Exile target creature or planeswalker.
        addCastingCost(AnyOfCost.of(SacrificePermanentCost.creature(), new PayManaCost("{3}{B}")));
        target(new PermanentPredicateTargetFilter(
                new PermanentAnyOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentIsPlaneswalkerPredicate()
                )),
                "Target must be a creature or planeswalker"))
                .addSpellEffect(new ExileTargetPermanentEffect());
    }
}
