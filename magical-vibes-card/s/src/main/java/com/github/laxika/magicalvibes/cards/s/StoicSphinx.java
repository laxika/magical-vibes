package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "OTJ", collectorNumber = "71")
public class StoicSphinx extends Card {

    public StoicSphinx() {
        addStaticEffect(new ConditionalEffect(
                new NotCondition(Conditions.castSpellThisTurn()),
                new GrantKeywordEffect(Keyword.HEXPROOF, Subjects.source())));
    }
}
