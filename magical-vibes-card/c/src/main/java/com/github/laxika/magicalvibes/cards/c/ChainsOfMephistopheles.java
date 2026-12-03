package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;

@CardRegistration(set = "LEG", collectorNumber = "91")
@CardRegistration(set = "ME1", collectorNumber = "63")
public class ChainsOfMephistopheles extends Card {

    public ChainsOfMephistopheles() {
        addStaticEffect(DrawReplacementEffect.instead(PlayerRelation.ANY,
                        new DiscardEffect(1, Subjects.triggeringPlayer()),
                        new ConditionalEffect(HappenedThisWay.discarded(),
                                new DrawCardEffect(1, Subjects.triggeringPlayer())),
                        new ConditionalEffect(new NotCondition(HappenedThisWay.discarded()),
                                new MillEffect(1, Subjects.triggeringPlayer())))
                .exceptFirstDrawInEachDrawStep());
    }
}
