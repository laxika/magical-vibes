package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "SOK", collectorNumber = "88")
public class ShinenOfFearsChill extends Card {

    public ShinenOfFearsChill() {
        addStaticEffect(new CantBlockEffect());

        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(false, "{1}{B}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target())),
                "Channel — {1}{B}, Discard this card: Target creature can't block this turn.",
                TargetFilters.creature()));
    }
}
