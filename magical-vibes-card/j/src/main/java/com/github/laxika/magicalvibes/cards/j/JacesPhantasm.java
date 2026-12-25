package com.github.laxika.magicalvibes.cards.j;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "M13", collectorNumber = "57")
@CardRegistration(set = "DDM", collectorNumber = "3")
@CardRegistration(set = "IMA", collectorNumber = "60")
public class JacesPhantasm extends Card {

    public JacesPhantasm() {
        // This creature gets +4/+4 as long as an opponent has ten or more cards in their graveyard.
        addStaticEffect(new ConditionalEffect(Conditions.anOpponent(Conditions.cardsInGraveyardAtLeast(10)),
                new StaticBoostEffect(4, 4, Subjects.source())));
    }
}
