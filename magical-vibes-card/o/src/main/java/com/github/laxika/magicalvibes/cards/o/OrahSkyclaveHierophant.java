package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.TriggeringPermanentManaValue;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardStatAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ZNR", collectorNumber = "233")
public class OrahSkyclaveHierophant extends Card {

    public OrahSkyclaveHierophant() {
        PutCardsOntoBattlefieldEffect returnCleric = PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(
                new CardAllOfPredicate(List.of(
                        new CardSubtypePredicate(CardSubtype.CLERIC),
                        CardStatAmountPredicate.manaValueLessThan(new TriggeringPermanentManaValue()))));

        addTrigger(Triggers.dies(
                        new PermanentHasSubtypePredicate(CardSubtype.CLERIC),
                        ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL),
                returnCleric);
    }
}
