package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "M10", collectorNumber = "14")
@CardRegistration(set = "DDG", collectorNumber = "23")
public class HarmsWay extends Card {

    public HarmsWay() {
        addSpellEffect(ChooseDamageSourceEffect.any());
        addSpellEffect(RedirectDamageEffect.toAnyTarget()
                .dealtTo(Subjects.permanentsYouControl(), Subjects.you()).byChosenSource().next(2));
    }
}
