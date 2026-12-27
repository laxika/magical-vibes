package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "10E", collectorNumber = "262")
@CardRegistration(set = "A25", collectorNumber = "168")
@CardRegistration(set = "7ED", collectorNumber = "242")
@CardRegistration(set = "8ED", collectorNumber = "244")
@CardRegistration(set = "9ED", collectorNumber = "239")
@CardRegistration(set = "M10", collectorNumber = "177")
@CardRegistration(set = "UDS", collectorNumber = "104")
@CardRegistration(set = "LTC", collectorNumber = "239")
public class ElvishPiper extends Card {

    public ElvishPiper() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{G}",
                List.of(new MayEffect(
                        PutCardsOntoBattlefieldEffect.fromYourHand(new CardTypePredicate(CardType.CREATURE), "a creature card"),
                        "Put a creature card from your hand onto the battlefield?"
                )),
                "{G}, {T}: You may put a creature card from your hand onto the battlefield."
        ));
    }
}
