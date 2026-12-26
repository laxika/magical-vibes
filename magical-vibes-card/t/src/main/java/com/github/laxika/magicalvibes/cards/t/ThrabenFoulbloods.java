package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.Set;

@CardRegistration(set = "EMN", collectorNumber = "108")
@CardRegistration(set = "SIR", collectorNumber = "135")
public class ThrabenFoulbloods extends Card {

    public ThrabenFoulbloods() {
        // Delirium — This creature gets +1/+1 and has menace as long as there are four or more
        // card types among cards in your graveyard.
        addStaticEffect(new ConditionalEffect(
                Conditions.delirium(), new StaticBoostEffect(1, 1, Set.of(Keyword.MENACE), Subjects.source())));
    }
}
