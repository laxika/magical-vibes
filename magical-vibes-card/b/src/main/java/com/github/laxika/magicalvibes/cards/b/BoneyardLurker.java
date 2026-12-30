package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "IKO", collectorNumber = "178")
public class BoneyardLurker extends Card {

    public BoneyardLurker() {
        addCastingOption(AlternateHandCast.mutate("{2}{B/G}{B/G}"));
        addTrigger(Triggers.mutates(), PutCardsIntoHandEffect.targetFromYourGraveyard(
                new CardIsPermanentPredicate()));
    }
}
