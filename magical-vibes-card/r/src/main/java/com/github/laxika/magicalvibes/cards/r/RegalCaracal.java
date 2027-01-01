package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.Set;

@CardRegistration(set = "AKH", collectorNumber = "24")
@CardRegistration(set = "SLD", collectorNumber = "23")
public class RegalCaracal extends Card {

    public RegalCaracal() {
        // Other Cats you control get +1/+1 and have lifelink.
        addStaticEffect(new StaticBoostEffect(1, 1, Set.of(Keyword.LIFELINK), Subjects.otherPermanentsYouControl(),
                new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.CAT))));

        // When Regal Caracal enters, create two 1/1 white Cat creature tokens with lifelink.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Cat", 1, 1, CardColor.WHITE, CardSubtype.CAT).withAmount(2)
                        .withKeywords(Keyword.LIFELINK));
    }
}
