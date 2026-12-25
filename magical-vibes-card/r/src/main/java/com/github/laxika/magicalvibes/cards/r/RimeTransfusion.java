package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "CSP", collectorNumber = "68")
public class RimeTransfusion extends Card {

    public RimeTransfusion() {
        target(TargetFilters.creature())
                .addStaticEffect(new StaticBoostEffect(2, 1, Subjects.attachedCreature()))
                .addStaticEffect(new GrantActivatedAbilityEffect(
                        new ActivatedAbility(
                                false,
                                "{S}",
                                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(new CanBeBlockedOnlyByFilterEffect(
                                        new PermanentHasSupertypePredicate(CardSupertype.SNOW),
                                        "snow creatures"), Subjects.source())),
                                "{S}: This creature can't be blocked this turn except by snow creatures."
                        ),
                        Subjects.attachedCreature()
                ));
    }
}
