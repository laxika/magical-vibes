package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "WWK", collectorNumber = "18")
public class RestForTheWeary extends Card {

    public RestForTheWeary() {
        addSpellEffect(new ConditionalReplacementEffect(
                Conditions.permanentsEnteredThisTurnAtLeast(1, new CardTypePredicate(CardType.LAND)),
                new GainLifeEffect(4, Subjects.targetPlayer()),
                new GainLifeEffect(8, Subjects.targetPlayer())
        ));
    }
}
