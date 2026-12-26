package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "EMN", collectorNumber = "159")
@CardRegistration(set = "SIR", collectorNumber = "196")
@CardRegistration(set = "DSC", collectorNumber = "180")
public class GnarlwoodDryad extends Card {

    public GnarlwoodDryad() {
        addStaticEffect(new ConditionalEffect(
                Conditions.delirium(), new StaticBoostEffect(2, 2, Subjects.source())));
    }
}
