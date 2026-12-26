package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

@CardRegistration(set = "DRK", collectorNumber = "38")
public class WaterWurm extends Card {

    public WaterWurm() {
        // This creature gets +0/+1 as long as an opponent controls an Island.
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(new ControlsPermanent(new PermanentHasSubtypePredicate(CardSubtype.ISLAND))),
                new StaticBoostEffect(0, 1, Subjects.source())));
    }
}
