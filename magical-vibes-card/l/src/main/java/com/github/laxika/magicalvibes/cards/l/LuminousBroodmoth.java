package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "IKO", collectorNumber = "21")
@CardRegistration(set = "FIC", collectorNumber = "246")
@CardRegistration(set = "BLC", collectorNumber = "74")
@CardRegistration(set = "BLC", collectorNumber = "144")
public class LuminousBroodmoth extends Card {

    public LuminousBroodmoth() {
        CardEffect returnWithoutFlying = new PutCardsOntoBattlefieldEffect(Subjects.triggeringCards()).withCounters(CounterType.FLYING, 1);
        addTrigger(Triggers.creatureDies(
                        new PermanentNotPredicate(new PermanentHasKeywordPredicate(Keyword.FLYING)),
                        ObjectRelation.YOU_CONTROL),
                returnWithoutFlying);
    }
}
