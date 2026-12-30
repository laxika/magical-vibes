package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ISD", collectorNumber = "192")
public class MakeAWish extends Card {

    public MakeAWish() {
        // Return two cards at random from your graveyard to your hand.
        addSpellEffect(PutCardsIntoHandEffect.chosenFromYourGraveyard(ChooseCardEffect.atRandom(
                Subjects.cardsInYourGraveyard(null),
                new Fixed(2),
                "cards in your graveyard")));
    }
}
