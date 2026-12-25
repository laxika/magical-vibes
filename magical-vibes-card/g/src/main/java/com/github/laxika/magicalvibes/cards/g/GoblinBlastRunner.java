package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.Set;

@CardRegistration(set = "BRO", collectorNumber = "137")
public class GoblinBlastRunner extends Card {

    public GoblinBlastRunner() {
        addStaticEffect(new ConditionalEffect(
                Conditions.sacrificedPermanentThisTurn(),
                new StaticBoostEffect(2, 0, Set.of(Keyword.MENACE), Subjects.source())));
    }
}
