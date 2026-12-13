package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.SourceHasDealtDamage;
import com.github.laxika.magicalvibes.model.effect.CantBeCounteredEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "FRA", collectorNumber = "265")
public class RuricTharMagecrusher extends Card {

    public RuricTharMagecrusher() {
        // This spell can't be countered.
        addStaticEffect(new CantBeCounteredEffect());

        // Hexproof as long as Ruric Thar hasn't dealt combat damage yet.
        addStaticEffect(new ConditionalEffect(
                new NotCondition(SourceHasDealtDamage.combat()),
                new GrantKeywordEffect(Keyword.HEXPROOF, Subjects.source())));
    }
}
