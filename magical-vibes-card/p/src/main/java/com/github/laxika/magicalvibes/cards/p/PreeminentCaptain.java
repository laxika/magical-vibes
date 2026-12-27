package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MOR", collectorNumber = "20")
@CardRegistration(set = "M15", collectorNumber = "25")
public class PreeminentCaptain extends Card {

    public PreeminentCaptain() {
        // First strike is auto-loaded from Scryfall.
        // Whenever this creature attacks, you may put a Soldier creature card from your hand
        // onto the battlefield tapped and attacking. (Declinable via the card choice.)
        addTrigger(Triggers.attacks(), PutCardsOntoBattlefieldEffect.fromYourHand(
                new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardSubtypePredicate(CardSubtype.SOLDIER))),
                "a Soldier creature card", PutCardsOntoBattlefieldEffect::enteringTappedAndAttacking));
    }
}
