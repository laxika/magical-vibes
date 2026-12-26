package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "ELD", collectorNumber = "140")
public class SearingBarrage extends Card {

    public SearingBarrage() {
        target(TargetFilters.creature())
                .addSpellEffect(DealDamageEffect.toTargetCreature(5))
                .addSpellEffect(new ConditionalEffect(
                        Conditions.spentToCastAtLeast(3, ManaColor.RED),
                        DealDamageEffect.to(Subjects.controllerOf(Subjects.target()), 3)));
    }
}
