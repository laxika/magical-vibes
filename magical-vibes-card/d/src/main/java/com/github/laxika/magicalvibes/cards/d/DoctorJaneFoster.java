package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MSC", collectorNumber = "757")
public class DoctorJaneFoster extends Card {

    public DoctorJaneFoster() {
        CardAllOfPredicate creatureWithManaValueThreeOrLess = new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.CREATURE),
                new CardMaxManaValuePredicate(3)));

        addTrigger(Triggers.enters(ObjectRelation.THIS), new ConditionalReplacementEffect(
                Conditions.gainedLifeThisTurn(),
                PutCardsIntoHandEffect.targetFromYourGraveyard(creatureWithManaValueThreeOrLess),
                PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(creatureWithManaValueThreeOrLess)));
    }
}
