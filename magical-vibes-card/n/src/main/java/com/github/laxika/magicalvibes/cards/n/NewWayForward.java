package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "TDM", collectorNumber = "211")
public class NewWayForward extends Card {

    public NewWayForward() {
        ChooseDamageSourceEffect.any().andPrevent(PreventDamageEffect.toYou().onlyNextTime()
                .andThen(new QueueReflexiveAbilityEffect(SequenceEffect.of(
                        DealDamageEffect.to(Subjects.triggeringPlayer(), new EventValue()),
                        new DrawCardEffect(new EventValue())))))
                .forEach(this::addSpellEffect);
    }
}
