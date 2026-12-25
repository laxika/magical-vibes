package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSupertypeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseSupertypeEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "CSP", collectorNumber = "49")
public class ThermalFlux extends Card {

    public ThermalFlux() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Target nonsnow permanent becomes snow until end of turn",
                        GrantStaticEffectToPermanentsEffect.untilEndOfTurn(
                                GrantSupertypeEffect.adds(CardSupertype.SNOW), Subjects.target()),
                        new PermanentPredicateTargetFilter(
                                new PermanentNotPredicate(new PermanentHasSupertypePredicate(CardSupertype.SNOW)),
                                "Target must be a nonsnow permanent.")),
                new ChooseOneEffect.ChooseOneOption(
                        "Target snow permanent isn't snow until end of turn",
                        GrantStaticEffectToPermanentsEffect.untilEndOfTurn(new LoseSupertypeEffect(CardSupertype.SNOW),
                                Subjects.target()),
                        new PermanentPredicateTargetFilter(
                                new PermanentHasSupertypePredicate(CardSupertype.SNOW),
                                "Target must be a snow permanent."))
        )));
        addSpellEffect(RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(1)));
    }
}
