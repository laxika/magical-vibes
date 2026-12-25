package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "EOE", collectorNumber = "8")
public class BrightspearZealot extends Card {

    public BrightspearZealot() {
        addStaticEffect(new ConditionalEffect(
                Conditions.spellsCastThisTurnAtLeast(2),
                new StaticBoostEffect(2, 0, Subjects.source())));
    }
}
