package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ShuffleTargetCardsFromGraveyardIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "ODY", collectorNumber = "261")
public class PipersMelody extends Card {

    public PipersMelody() {
        addSpellEffect(ShuffleTargetCardsFromGraveyardIntoLibraryEffect.fromYourGraveyardAlwaysShuffling(
                new CardTypePredicate(CardType.CREATURE), ShuffleTargetCardsFromGraveyardIntoLibraryEffect.ANY_NUMBER));
    }
}
