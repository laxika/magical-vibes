package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ONS", collectorNumber = "239")
public class Tephraderm extends Card {

    public Tephraderm() {
        addTrigger(Triggers.sourceDealsDamageToThis().withDamageSourceFilter(new PermanentIsCreaturePredicate()),
                DealDamageEffect.to(Subjects.triggering(), new EventValue()));
        addTrigger(Triggers.sourceDealsDamageToThis().withDamageSourceSpellFilter(new CardTruePredicate()),
                DealDamageEffect.to(Subjects.controllerOf(Subjects.triggering()), new EventValue()));
    }
}
