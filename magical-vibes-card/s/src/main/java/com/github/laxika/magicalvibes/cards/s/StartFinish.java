package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.f.Finish;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;


/**
 * Start // Finish — front half (Start).
 * Instant — Create two 1/1 white Warrior creature tokens with vigilance.
 * Back half (Finish) is cast only from the graveyard via Aftermath (FlashbackCast on the back face).
 */
@CardRegistration(set = "AKH", collectorNumber = "215")
@CardRegistration(set = "AKR", collectorNumber = "264")
public class StartFinish extends Card {

    public StartFinish() {
        setBackFaceCard(new Finish());

        // Create two 1/1 white Warrior creature tokens with vigilance.
        addSpellEffect(CreateTokenEffect.creature("Warrior", 1, 1, CardColor.WHITE, CardSubtype.WARRIOR).withAmount(2)
                .withKeywords(Keyword.VIGILANCE));
    }

    @Override
    public String getBackFaceClassName() {
        return "Finish";
    }
}
