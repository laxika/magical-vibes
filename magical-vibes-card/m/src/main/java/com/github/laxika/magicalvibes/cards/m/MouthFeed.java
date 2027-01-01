package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.f.Feed;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


/**
 * Mouth // Feed — front half (Mouth).
 * Sorcery — Create a 3/3 green Hippo creature token.
 * Back half (Feed) is cast only from the graveyard via Aftermath (FlashbackCast on the back face).
 */
@CardRegistration(set = "AKH", collectorNumber = "214")
@CardRegistration(set = "AKR", collectorNumber = "202")
public class MouthFeed extends Card {

    public MouthFeed() {
        setBackFaceCard(new Feed());

        // Create a 3/3 green Hippo creature token.
        addSpellEffect(CreateTokenEffect.creature("Hippo", 3, 3, CardColor.GREEN, CardSubtype.HIPPO));
    }

    @Override
    public String getBackFaceClassName() {
        return "Feed";
    }
}
