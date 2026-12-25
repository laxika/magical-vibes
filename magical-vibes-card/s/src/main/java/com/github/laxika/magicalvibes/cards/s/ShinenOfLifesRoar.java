package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedByAllCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "SOK", collectorNumber = "149")
@CardRegistration(set = "ARC", collectorNumber = "69")
public class ShinenOfLifesRoar extends Card {

    public ShinenOfLifesRoar() {
        addStaticEffect(new MustBeBlockedByAllCreaturesEffect());

        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(false, "{2}{G}{G}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustBeBlockedByAllCreaturesEffect(),
                        Subjects.target())),
                "Channel — {2}{G}{G}, Discard this card: All creatures able to block target creature this turn do so.",
                TargetFilters.creature()));
    }
}
