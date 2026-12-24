package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "ONS", collectorNumber = "52")
public class Sandskin extends Card {

    public Sandskin() {
        target(TargetFilters.creature())
                .addStaticEffect(PreventDamageEffect.to(Subjects.attachedCreature()).combatOnly())
                .addStaticEffect(PreventDamageEffect.dealtBy(new PermanentIsHostOfSourceAuraPredicate()).combatOnly());
    }
}
