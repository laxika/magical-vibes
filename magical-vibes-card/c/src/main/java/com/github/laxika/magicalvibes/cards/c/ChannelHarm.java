package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "FRF", collectorNumber = "7")
public class ChannelHarm extends Card {

    public ChannelHarm() {
        target(TargetFilters.creature()).addSpellEffect(PreventDamageEffect
                .toYouAnd(Subjects.permanentsYouControl()).fromSourcesOpponentsControl()
                .andThen(PreventionRider.of(DealDamageEffect.toTargetCreature(new EventValue())).mayDo()));
    }
}
