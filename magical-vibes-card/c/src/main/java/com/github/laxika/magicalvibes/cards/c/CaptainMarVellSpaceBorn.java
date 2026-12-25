package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantFlashToCardTypeEffect;

@CardRegistration(set = "MSH", collectorNumber = "12")
public class CaptainMarVellSpaceBorn extends Card {

    public CaptainMarVellSpaceBorn() {
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.castSpellThisTurn()),
                new GrantFlashToCardTypeEffect(null)));
    }
}
