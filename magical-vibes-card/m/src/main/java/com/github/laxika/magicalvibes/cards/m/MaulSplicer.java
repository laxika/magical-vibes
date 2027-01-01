package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "NPH", collectorNumber = "114")
public class MaulSplicer extends Card {

    public MaulSplicer() {
        // When Maul Splicer enters the battlefield, create two 3/3 colorless Phyrexian Golem artifact creature tokens.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.colorlessCreature("Phyrexian Golem", 3, 3, CardSubtype.PHYREXIAN, CardSubtype.GOLEM)
                        .withAmount(2).withTypes(CardType.ARTIFACT));

        // Golem creatures you control have trample.
        addStaticEffect(new GrantKeywordEffect(
                Keyword.TRAMPLE, Subjects.creaturesYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.GOLEM)));
    }
}
