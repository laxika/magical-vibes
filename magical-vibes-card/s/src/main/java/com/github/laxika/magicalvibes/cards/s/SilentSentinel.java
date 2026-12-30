package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "BNG", collectorNumber = "26")
@CardRegistration(set = "C15", collectorNumber = "81")
@CardRegistration(set = "C18", collectorNumber = "75")
public class SilentSentinel extends Card {

    public SilentSentinel() {
        addTrigger(Triggers.attacks(), new MayEffect(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(
                new CardTypePredicate(CardType.ENCHANTMENT)), "Return the targeted enchantment card to the battlefield?"));
    }
}
