package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.Set;

@CardRegistration(set = "ZNR", collectorNumber = "116")
public class NimanaSkitterSneak extends Card {

    public NimanaSkitterSneak() {
        addStaticEffect(new ConditionalEffect(Conditions.anOpponent(Conditions.cardsInGraveyardAtLeast(8)),
                new StaticBoostEffect(1, 0, Set.of(Keyword.MENACE), Subjects.source())));
    }
}
