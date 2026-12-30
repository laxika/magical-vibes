package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Morbid;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ISD", collectorNumber = "210")
public class WoodlandSleuth extends Card {

    public WoodlandSleuth() {
        // Morbid — When Woodland Sleuth enters the battlefield,
        // if a creature died this turn, return a creature card at random
        // from your graveyard to your hand.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                TriggerOptions.DEFAULT.withInterveningIf(new Morbid()),
                PutCardsIntoHandEffect.chosenFromYourGraveyard(ChooseCardEffect.atRandom(
                        Subjects.cardsInYourGraveyard(new CardTypePredicate(CardType.CREATURE)),
                        "creature cards in your graveyard")));
    }
}
