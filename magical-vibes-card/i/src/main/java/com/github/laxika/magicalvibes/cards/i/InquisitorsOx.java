package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.Set;

@CardRegistration(set = "SOI", collectorNumber = "24")
@CardRegistration(set = "MB1", collectorNumber = "139")
public class InquisitorsOx extends Card {

    public InquisitorsOx() {
        // Delirium — This creature gets +1/+0 and has vigilance as long as there are four or more
        // card types among cards in your graveyard.
        addStaticEffect(new ConditionalEffect(
                Conditions.delirium(),
                new StaticBoostEffect(1, 0, Set.of(Keyword.VIGILANCE), Subjects.source())));
    }
}
