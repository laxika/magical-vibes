package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;

@CardRegistration(set = "MID", collectorNumber = "183")
@CardRegistration(set = "DBL", collectorNumber = "183")
public class DryadsRevival extends Card {

    public DryadsRevival() {
        // Return target card from your graveyard to your hand.
        addSpellEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(null));

        addCastingOption(new FlashbackCast("{4}{G}"));
    }
}
