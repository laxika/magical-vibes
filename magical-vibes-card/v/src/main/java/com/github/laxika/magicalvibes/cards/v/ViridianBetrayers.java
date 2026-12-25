package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "NPH", collectorNumber = "124")
public class ViridianBetrayers extends Card {

    public ViridianBetrayers() {
        // Viridian Betrayers has infect as long as an opponent is poisoned.
        addStaticEffect(new ConditionalEffect(Conditions.anOpponent(Conditions.poisonCountersAtLeast(1)), 
                        new GrantKeywordEffect(Keyword.INFECT, Subjects.source())));
    }
}
