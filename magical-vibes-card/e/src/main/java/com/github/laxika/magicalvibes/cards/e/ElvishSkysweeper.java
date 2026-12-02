package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "RAV", collectorNumber = "162")
@CardRegistration(set = "GN3", collectorNumber = "95")
@CardRegistration(set = "C13", collectorNumber = "143")
@CardRegistration(set = "C14", collectorNumber = "192")
@CardRegistration(set = "CMA", collectorNumber = "104")
public class ElvishSkysweeper extends Card {

    public ElvishSkysweeper() {
        PermanentPredicate creatureWithFlying = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentHasKeywordPredicate(Keyword.FLYING)
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{4}{G}",
                List.of(SacrificePermanentCost.creature(), new DestroyTargetPermanentEffect(creatureWithFlying)),
                "{4}{G}, Sacrifice a creature: Destroy target creature with flying.",
                new PermanentPredicateTargetFilter(creatureWithFlying, "Target must be a creature with flying")
        ));
    }
}
