package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTriggeringPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ZEN", collectorNumber = "228")
@CardRegistration(set = "ZNE", collectorNumber = "29")
@CardRegistration(set = "TLE", collectorNumber = "61")
public class ValakutTheMoltenPinnacle extends Card {

    public ValakutTheMoltenPinnacle() {
        addStaticEffect(new EntersTappedEffect());
        addTrigger(Triggers.enters(
                        new PermanentAllOfPredicate(List.of(
                                Triggers.LAND,
                                new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN))),
                        ObjectRelation.YOU_CONTROL),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.controlsAtLeast(5,
                        new PermanentAllOfPredicate(List.of(
                                new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN),
                                new PermanentNotPredicate(new PermanentIsTriggeringPermanentPredicate()))))),
                new MayEffect(DealDamageEffect.toAnyTarget(3), "Deal 3 damage to any target?"));
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.RED));
    }
}
