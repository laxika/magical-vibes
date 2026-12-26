package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.CantBeCounteredEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "LGN", collectorNumber = "143")
public class VexingBeetle extends Card {

    public VexingBeetle() {
        addStaticEffect(new CantBeCounteredEffect());
        addStaticEffect(new ConditionalEffect(
                new NotCondition(Conditions.anOpponent(new ControlsPermanent(new PermanentIsCreaturePredicate()))),
                new StaticBoostEffect(3, 3, Subjects.source())));
    }
}
