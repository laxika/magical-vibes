package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.PermanentMatches;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

import java.util.List;

/** Wonderscape Sage. */
@CardRegistration(set = "M3C", collectorNumber = "49")
@CardRegistration(set = "M3C", collectorNumber = "101")
public class WonderscapeSage extends Card {

    public WonderscapeSage() {
        addActivatedAbility(new ActivatedAbility(
                true, null,
                List.of(
                        ReturnPermanentToHandCost.youControl(new PermanentIsLandPredicate(), "land you control")
                                .withReturnedPermanentTracked(),
                        new DrawCardEffect(1),
                        new ConditionalEffect(new NotCondition(new PermanentMatches(Subjects.paidAsCost(),
                                new PermanentHasAnySubtypePredicate(CardSubtype.nonbasicLandTypes()))),
                                new DiscardEffect(1, Subjects.you()))),
                "{T}, Return a land you control to its owner's hand: Draw a card. Then discard a card unless that land had a nonbasic land type."
        ));
    }
}
