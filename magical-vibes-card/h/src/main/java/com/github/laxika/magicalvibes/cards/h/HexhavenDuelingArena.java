package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttackedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "181")
public class HexhavenDuelingArena extends Card {

    public HexhavenDuelingArena() {
        // {T}: Add {C}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));

        // {2}, {T}: Target creature that attacked this turn becomes prepared. Activate only as a sorcery.
        addActivatedAbility(new ActivatedAbility(true, "{2}",
                List.of(BecomePreparedEffect.ofTarget()),
                "{2}, {T}: Target creature that attacked this turn becomes prepared. Activate only as a sorcery.",
                new PermanentPredicateTargetFilter(new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(), new PermanentAttackedThisTurnPredicate())),
                        "Target must be a creature that attacked this turn"),
                null, null, ActivationTimingRestriction.SORCERY_SPEED));

        // {4}, {T}: Target creature becomes prepared.
        addActivatedAbility(new ActivatedAbility(true, "{4}",
                List.of(BecomePreparedEffect.ofTarget()),
                "{4}, {T}: Target creature becomes prepared.",
                TargetFilters.creature()));
    }
}
