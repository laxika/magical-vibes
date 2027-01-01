package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


@CardRegistration(set = "INR", collectorNumber = "242")
@CardRegistration(set = "INR", collectorNumber = "432")
@CardRegistration(set = "MID", collectorNumber = "229")
@CardRegistration(set = "TLE", collectorNumber = "50")
@CardRegistration(set = "DBL", collectorNumber = "229")
public class JoinTheDance extends Card {

    public JoinTheDance() {
        // Create two 1/1 white Human creature tokens.
        addSpellEffect(CreateTokenEffect.creature("Human", 1, 1, CardColor.WHITE, CardSubtype.HUMAN).withAmount(2));
        // Flashback {3}{G}{W}
        addCastingOption(new FlashbackCast("{3}{G}{W}"));
    }
}
