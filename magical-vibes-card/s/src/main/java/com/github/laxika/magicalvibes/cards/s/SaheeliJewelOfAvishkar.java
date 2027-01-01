package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "FRA", collectorNumber = "275")
public class SaheeliJewelOfAvishkar extends Card {

    public SaheeliJewelOfAvishkar() {
        // Thopters you control have haste.
        addStaticEffect(new GrantKeywordEffect(Keyword.HASTE,
                Subjects.creaturesYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.THOPTER)));

        // Whenever you cast a noncreature spell, create a 1/1 colorless Thopter artifact creature token with flying.
        addTrigger(Triggers.youCastSpell().withFilter(new CardNotPredicate(new CardTypePredicate(CardType.CREATURE))),
                CreateTokenEffect.colorlessCreature("Thopter", 1, 1, CardSubtype.THOPTER).withTypes(CardType.ARTIFACT)
                        .withKeywords(Keyword.FLYING));
    }
}
