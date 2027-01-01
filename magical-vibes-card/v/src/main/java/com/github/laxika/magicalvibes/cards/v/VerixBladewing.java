package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "DOM", collectorNumber = "149")
@CardRegistration(set = "TDC", collectorNumber = "243")
@CardRegistration(set = "SCD", collectorNumber = "168")
public class VerixBladewing extends Card {

    public VerixBladewing() {
        // Kicker {3}
        addStaticEffect(new KickerEffect("{3}"));

        // When Verix Bladewing enters, if it was kicked, create Karox Bladewing,
        // a legendary 4/4 red Dragon creature token with flying.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                TriggerOptions.DEFAULT.withInterveningIf(new Kicked()),
                CreateTokenEffect.creature("Karox Bladewing", 4, 4, CardColor.RED, CardSubtype.DRAGON).legendary()
                        .withKeywords(Keyword.FLYING));
    }
}
