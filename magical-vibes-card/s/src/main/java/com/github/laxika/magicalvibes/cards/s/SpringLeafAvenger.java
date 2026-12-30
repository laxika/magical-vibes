package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "NEO", collectorNumber = "208")
public class SpringLeafAvenger extends Card {

    public SpringLeafAvenger() {
        addNinjutsu("{3}{G}");
        addTrigger(Triggers.dealsCombatDamageToPlayer(), PutCardsIntoHandEffect.targetFromYourGraveyard(
                new CardIsPermanentPredicate()));
    }
}
