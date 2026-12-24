package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "DOM", collectorNumber = "20")
public class HealingGrace extends Card {

    public HealingGrace() {
        ChooseDamageSourceEffect.any().andPrevent(PreventDamageEffect.to(Subjects.target(), Subjects.targetPlayer()).preventingNext(3))
                .forEach(this::addSpellEffect);
        addSpellEffect(new GainLifeEffect(3));
    }
}
