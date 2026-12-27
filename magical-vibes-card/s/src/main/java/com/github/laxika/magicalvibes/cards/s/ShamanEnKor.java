package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "STH", collectorNumber = "15")
@CardRegistration(set = "TPR", collectorNumber = "27")
public class ShamanEnKor extends Card {

    public ShamanEnKor() {
        addActivatedAbility(new ActivatedAbility(false, "{0}",
                List.of(RedirectDamageEffect.to(Subjects.target()).dealtTo(Subjects.source()).next(1)),
                "{0}: The next 1 damage that would be dealt to this creature this turn is dealt to target "
                        + "creature you control instead.",
                TargetFilters.creatureYouControl()));
        addActivatedAbility(new ActivatedAbility(false, "{1}{W}",
                List.of(ChooseDamageSourceEffect.any(),
                        RedirectDamageEffect.to(Subjects.source()).dealtTo(Subjects.target())
                                .byChosenSource().onlyNextTime()),
                "{1}{W}: The next time a source of your choice would deal damage to target creature this turn, "
                        + "that damage is dealt to this creature instead.",
                TargetFilters.creature()));
    }
}
