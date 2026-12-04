package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DeclareTargetEffect;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantedPredicate;

import java.util.List;

@CardRegistration(set = "10E", collectorNumber = "103")
@CardRegistration(set = "TMP", collectorNumber = "83")
public class RootwaterMatriarch extends Card {

    public RootwaterMatriarch() {
        // Any creature may be targeted; an unenchanted one isn't gained control of (ruling).
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(DeclareTargetEffect.of(TargetPredicates.creature()),
                        GainControlOfTargetEffect.whileMatches(Subjects.targetDeclaredElsewhere(),
                                new PermanentIsEnchantedPredicate())),
                "{T}: Gain control of target creature for as long as that creature is enchanted."
        ));
    }
}
