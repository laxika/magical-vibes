package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "MH1", collectorNumber = "49")
public class Eyekite extends Card {

    public Eyekite() {
        addStaticEffect(new ConditionalEffect(
                Conditions.cardsDrawnThisTurnAtLeast(2),
                new StaticBoostEffect(2, 0, Subjects.source())));
    }
}
