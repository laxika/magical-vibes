package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ISD", collectorNumber = "102")
@CardRegistration(set = "DDQ", collectorNumber = "58")
@CardRegistration(set = "SIS", collectorNumber = "30")
public class Ghoulraiser extends Card {

    public Ghoulraiser() {
        // When Ghoulraiser enters the battlefield, return a Zombie card at random
        // from your graveyard to your hand.
        addTrigger(Triggers.enters(ObjectRelation.THIS), PutCardsIntoHandEffect.chosenFromYourGraveyard(
                ChooseCardEffect.atRandom(
                        Subjects.cardsInYourGraveyard(new CardSubtypePredicate(CardSubtype.ZOMBIE)),
                        "Zombie cards in your graveyard")));
    }
}
