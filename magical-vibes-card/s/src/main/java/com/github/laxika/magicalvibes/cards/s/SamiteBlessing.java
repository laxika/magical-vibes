package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;


@CardRegistration(set = "STH", collectorNumber = "13")
public class SamiteBlessing extends Card {

    public SamiteBlessing() {
        target(TargetFilters.creature())
                .addStaticEffect(new GrantActivatedAbilityEffect(
                        new ActivatedAbility(
                                true,
                                null,
                                ChooseDamageSourceEffect.any().andPrevent(PreventDamageEffect.allToTargetCreatures().onlyNextTime()),
                                "{T}: The next time a source of your choice would deal damage to target creature this turn, prevent that damage.",
                                TargetFilters.creature()
                        ),
                        Subjects.attachedCreature()
                ));
    }
}
