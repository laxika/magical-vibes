package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;

import java.util.Set;

@CardRegistration(set = "MIR", collectorNumber = "276")
public class RadiantEssence extends Card {

    public RadiantEssence() {
        // This creature gets +1/+2 as long as an opponent controls a black permanent.
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(new ControlsPermanent(new PermanentColorInPredicate(Set.of(CardColor.BLACK)))),
                new StaticBoostEffect(1, 2, Subjects.source())));
    }
}
