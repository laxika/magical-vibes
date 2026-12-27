package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "DIS", collectorNumber = "6")
@CardRegistration(set = "RVR", collectorNumber = "12")
public class Carom extends Card {

    public Carom() {
        target(TargetFilters.creature());
        target(TargetFilters.creature()).addSpellEffect(RedirectDamageEffect.to(Subjects.target(1))
                .dealtTo(Subjects.target(0)).next(1));
        addSpellEffect(new DrawCardEffect());
    }
}
