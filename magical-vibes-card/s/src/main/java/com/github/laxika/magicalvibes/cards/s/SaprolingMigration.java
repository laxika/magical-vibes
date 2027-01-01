package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;


@CardRegistration(set = "DOM", collectorNumber = "178")
public class SaprolingMigration extends Card {

    public SaprolingMigration() {
        // Kicker {4}
        addStaticEffect(new KickerEffect("{4}"));
        // Create two 1/1 green Saproling creature tokens.
        // If this spell was kicked, create four of those tokens instead.
        addSpellEffect(new ConditionalReplacementEffect(new Kicked(), 
                CreateTokenEffect.creature("Saproling", 1, 1, CardColor.GREEN, CardSubtype.SAPROLING).withAmount(2),
                CreateTokenEffect.creature("Saproling", 1, 1, CardColor.GREEN, CardSubtype.SAPROLING).withAmount(4)
        ));
    }
}
