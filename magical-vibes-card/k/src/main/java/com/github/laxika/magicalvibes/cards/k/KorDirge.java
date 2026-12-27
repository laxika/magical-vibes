package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "PLC", collectorNumber = "87")
@CardRegistration(set = "TSR", collectorNumber = "120")
public class KorDirge extends Card {

    public KorDirge() {
        addSpellEffect(ChooseDamageSourceEffect.any());
        target(TargetFilters.creatureYouControl());
        target(TargetFilters.creature())
                .addSpellEffect(RedirectDamageEffect.to(Subjects.target(1))
                        .dealtTo(Subjects.target(0)).byChosenSource());
    }
}
