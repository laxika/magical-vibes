package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.Set;

@CardRegistration(set = "EMN", collectorNumber = "150")
public class BackwoodsSurvivalists extends Card {

    public BackwoodsSurvivalists() {
        // Delirium — This creature gets +1/+1 and has trample as long as there are four or more card types among cards in your graveyard.
        addStaticEffect(new ConditionalEffect(Conditions.delirium(),
                new StaticBoostEffect(1, 1, Set.of(Keyword.TRAMPLE), Subjects.source())));
    }
}
