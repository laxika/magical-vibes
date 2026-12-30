package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Freerunning;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "ACR", collectorNumber = "30")
public class RestartSequence extends Card {

    public RestartSequence() {
        addCastingOption(new AlternateHandCast(
                "{1}{B}", new Freerunning(), false));
        addSpellEffect(PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(new CardTypePredicate(
                CardType.CREATURE)));
    }
}
