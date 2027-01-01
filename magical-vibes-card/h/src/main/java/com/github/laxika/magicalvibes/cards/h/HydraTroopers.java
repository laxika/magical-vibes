package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MSH", collectorNumber = "101")
public class HydraTroopers extends Card {

    public HydraTroopers() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new ConditionalReplacementEffect(
                Conditions.cardsInGraveyardAtLeast(2, new CardTypePredicate(CardType.CREATURE)),
                new MillEffect(2, Subjects.you()),
                CreateTokenEffect.creature("Villain", 2, 1, CardColor.BLACK, CardSubtype.VILLAIN)
                        .withKeywords(Keyword.MENACE).tapped()));
    }
}
