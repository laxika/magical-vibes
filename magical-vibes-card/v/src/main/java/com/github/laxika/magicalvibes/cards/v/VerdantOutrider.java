package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastPredicate;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "196")
public class VerdantOutrider extends Card {

    public VerdantOutrider() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{G}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(new CanBeBlockedOnlyByFilterEffect(
                        new PermanentPowerAtLeastPredicate(3),
                        "creatures with power 3 or greater"), Subjects.source())),
                "{1}{G}: This creature can't be blocked by creatures with power 2 or less this turn."
        ));
    }
}
