package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

@CardRegistration(set = "DST", collectorNumber = "132")
public class MyrMatrix extends Card {

    public MyrMatrix() {
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.allCreatures(),
                new PermanentHasSubtypePredicate(CardSubtype.MYR)));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{5}",
                List.of(CreateTokenEffect.colorlessCreature("Myr", 1, 1, CardSubtype.MYR).withTypes(CardType.ARTIFACT)),
                "{5}: Create a 1/1 colorless Myr artifact creature token."
        ));
    }
}
