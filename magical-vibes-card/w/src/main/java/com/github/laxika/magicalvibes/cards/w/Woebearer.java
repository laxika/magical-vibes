package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MRD", collectorNumber = "83")
public class Woebearer extends Card {

    public Woebearer() {
        // Fear is auto-loaded from Scryfall.
        // Whenever this creature deals combat damage to a player, you may return target creature
        // card from your graveyard to your hand.
        addTrigger(Triggers.dealsCombatDamageToPlayer(), new MayEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(
                new CardTypePredicate(CardType.CREATURE)), "Return the targeted creature card to your hand?"));
    }
}
