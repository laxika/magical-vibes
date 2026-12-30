package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MRD", collectorNumber = "121")
public class Groffskithur extends Card {

    public Groffskithur() {
        addTrigger(Triggers.becomesBlocked(), new MayEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(
                new CardNamedPredicate("Groffskithur")), "Return the targeted Groffskithur card to your hand?"));
    }
}
