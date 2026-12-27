package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostAmountPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "TDC", collectorNumber = "44")
@CardRegistration(set = "TDC", collectorNumber = "84")
public class BroodcallerScourge extends Card {

    public BroodcallerScourge() {
        addTrigger(Triggers.creaturesYouControlDealCombatDamageToPlayer()
                        .withFilter(new PermanentHasSubtypePredicate(CardSubtype.DRAGON)),
                new MayEffect(
                        PutCardsOntoBattlefieldEffect.fromYourHand(new CardAllOfPredicate(List.of(
                                        new CardIsPermanentPredicate(),
                                        new CardManaValueAtMostAmountPredicate(new EventValue()))),
                                "a permanent card with mana value less than or equal to that damage"),
                        "Put a permanent card with mana value less than or equal to that damage from your hand onto the battlefield?"));
    }
}
