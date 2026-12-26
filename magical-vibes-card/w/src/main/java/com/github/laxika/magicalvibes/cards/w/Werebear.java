package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ODY", collectorNumber = "282")
@CardRegistration(set = "EMA", collectorNumber = "191")
@CardRegistration(set = "DMR", collectorNumber = "182")
public class Werebear extends Card {

    public Werebear() {
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.GREEN));
        addStaticEffect(new ConditionalEffect(
                Conditions.cardsInGraveyardAtLeast(7),
                new StaticBoostEffect(3, 3, Subjects.source())));
    }
}
