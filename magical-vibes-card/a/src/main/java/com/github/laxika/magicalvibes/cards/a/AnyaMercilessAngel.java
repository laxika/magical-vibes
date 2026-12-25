package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.OpponentsWithLifeAtMost;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "C15", collectorNumber = "41")
@CardRegistration(set = "MKC", collectorNumber = "199")
@CardRegistration(set = "CM2", collectorNumber = "8")
public class AnyaMercilessAngel extends Card {

    public AnyaMercilessAngel() {
        addStaticEffect(BoostEffect.self(
                new Scaled(new OpponentsWithLifeAtMost(0, true), 3),
                new Scaled(new OpponentsWithLifeAtMost(0, true), 3),
                Duration.STATIC));
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponent(Conditions.lifeBelowHalfStartingLife()),
                new GrantKeywordEffect(Keyword.INDESTRUCTIBLE, Subjects.source())));
    }
}
