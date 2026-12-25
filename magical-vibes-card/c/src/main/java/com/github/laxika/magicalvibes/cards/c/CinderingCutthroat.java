package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "BLB", collectorNumber = "208")
public class CinderingCutthroat extends Card {

    public CinderingCutthroat() {
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.lostLifeThisTurn()),
                new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(1))
        ));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{B/R}",
                List.of(new GrantKeywordEffect(Keyword.MENACE, Subjects.source())),
                "{1}{B/R}: This creature gains menace until end of turn."
        ));
    }
}
