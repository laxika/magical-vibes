package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "237")
public class TinybonesPocketNuisance extends Card {

    public TinybonesPocketNuisance() {
        // When Tinybones enters, each opponent discards a card.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new DiscardEffect(1, Subjects.eachOpponent()));

        // Whenever a player discards one or more cards, Tinybones deals 1 damage to each opponent.
        addTrigger(Triggers.playerDiscardsOneOrMoreCards(), DealDamageEffect.to(Subjects.eachOpponent(), 1));
    }
}
