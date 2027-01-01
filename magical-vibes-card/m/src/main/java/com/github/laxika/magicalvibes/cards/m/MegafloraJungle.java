package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MOC", collectorNumber = "57")
public class MegafloraJungle extends Card {

    public MegafloraJungle() {
        addStaticEffect(new StaticBoostEffect(2, 2, Subjects.otherCreatures(),
                new PermanentMaxManaValuePredicate(2)));
        addTrigger(Triggers.chaosEnsues(),
                CreateTokenEffect.creature("Butterfly", 1, 1, CardColor.GREEN, CardSubtype.INSECT)
                        .withKeywords(Keyword.FLYING));
    }
}
