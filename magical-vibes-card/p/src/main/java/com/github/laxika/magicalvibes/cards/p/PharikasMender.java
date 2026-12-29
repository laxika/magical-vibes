package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "THS", collectorNumber = "197")
public class PharikasMender extends Card {

    public PharikasMender() {
        // When this creature enters, you may return target creature or enchantment card from your graveyard to your hand.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new MayEffect(new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                        new CardAnyOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardTypePredicate(CardType.ENCHANTMENT))),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 1).exactly()),
                "Return the target card to your hand?"));
    }
}
