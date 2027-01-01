package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.FlipCoinWinEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;


@CardRegistration(set = "M14", collectorNumber = "147")
@CardRegistration(set = "UMA", collectorNumber = "140")
public class MoltenBirth extends Card {

    public MoltenBirth() {
        // Create two 1/1 red Elemental creature tokens, ...
        addSpellEffect(CreateTokenEffect.creature("Elemental", 1, 1, CardColor.RED, CardSubtype.ELEMENTAL)
                .withAmount(2));
        // ... then flip a coin. If you win the flip, return Molten Birth to its owner's hand.
        addSpellEffect(new FlipCoinWinEffect(ReturnToHandEffect.selfSpell()));
    }
}
