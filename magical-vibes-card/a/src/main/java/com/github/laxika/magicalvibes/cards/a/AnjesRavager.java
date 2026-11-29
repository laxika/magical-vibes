package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.MadnessCast;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;

@CardRegistration(set = "C19", collectorNumber = "22")
@CardRegistration(set = "VOC", collectorNumber = "141")
public class AnjesRavager extends Card {

    public AnjesRavager() {
        // This creature attacks each combat if able.
        addStaticEffect(new MustAttackEffect());

        // Whenever this creature attacks, discard your hand, then draw three cards.
        addTrigger(Triggers.attacks(), SequenceEffect.of(new DiscardHandEffect(), new DrawCardEffect(new Fixed(3))));

        // Madness {1}{R}
        addCastingOption(new MadnessCast("{1}{R}"));
    }
}
