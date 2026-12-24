package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

public class BlackPantherHopeEnduring extends Card {

    public BlackPantherHopeEnduring() {
        addStaticEffect(PreventDamageEffect.to(Subjects.source()));
        addTrigger(Triggers.dealsCombatDamageToPlayer(), new DrawCardEffect(1));
    }
}
