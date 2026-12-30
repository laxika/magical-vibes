package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "ODY", collectorNumber = "151")
public class MorgueTheft extends Card {

    public MorgueTheft() {
        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE)));
        addCastingOption(new FlashbackCast("{4}{B}"));
    }
}
