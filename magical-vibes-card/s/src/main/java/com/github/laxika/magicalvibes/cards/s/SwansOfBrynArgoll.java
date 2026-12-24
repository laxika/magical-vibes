package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "SHM", collectorNumber = "151")
@CardRegistration(set = "MM2", collectorNumber = "199")
public class SwansOfBrynArgoll extends Card {

    public SwansOfBrynArgoll() {
        addStaticEffect(PreventDamageEffect.to(Subjects.source()).andThen(
                PreventionRider.forEachSource(new DrawCardEffect(new EventValue(), Subjects.triggeringPlayer()))));
    }
}
