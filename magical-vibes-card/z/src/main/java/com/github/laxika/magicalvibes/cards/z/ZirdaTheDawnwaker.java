package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ActivatedAbilityKind;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceActivatedAbilityCostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentTruePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "IKO", collectorNumber = "233")
@CardRegistration(set = "MUL", collectorNumber = "65")
@CardRegistration(set = "MUL", collectorNumber = "130")
@CardRegistration(set = "MUL", collectorNumber = "195")
public class ZirdaTheDawnwaker extends Card {

    public ZirdaTheDawnwaker() {
        addStaticEffect(new ReduceActivatedAbilityCostEffect(new PermanentTruePredicate(), new Fixed(2), false, true,
                ActivatedAbilityKind.NON_MANA));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target())),
                "{1}, {T}: Target creature can't block this turn.",
                TargetFilters.creature()));
    }
}
