package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

@CardRegistration(set = "M20", collectorNumber = "59")
@CardRegistration(set = "VOC", collectorNumber = "104")
public class FloodOfTears extends Card {

    public FloodOfTears() {
        addSpellEffect(ReturnToHandEffect.allPermanentsMatchingThen(
                new PermanentNotPredicate(new PermanentIsLandPredicate()),
                4,
                new MayEffect(
                        PutCardsOntoBattlefieldEffect.fromYourHand(new CardIsPermanentPredicate(), "a permanent card"),
                        "Put a permanent card from your hand onto the battlefield?")));
    }
}
