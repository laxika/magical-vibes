package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.AttachmentsOnSource;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.Set;

@CardRegistration(set = "WOC", collectorNumber = "20")
@CardRegistration(set = "WOC", collectorNumber = "56")
public class TimberPaladin extends Card {

    public TimberPaladin() {
        addStaticEffect(new ConditionalEffect(
                exactlyAuras(1), new SetBasePowerToughnessEffect(3, 3, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                exactlyAuras(2), new SetBasePowerToughnessEffect(5, 5, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                exactlyAuras(2), new GrantKeywordEffect(Set.of(Keyword.VIGILANCE), Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.aurasOnSourceAtLeast(3),
                new SetBasePowerToughnessEffect(10, 10, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                Conditions.aurasOnSourceAtLeast(3),
                new GrantKeywordEffect(Set.of(Keyword.VIGILANCE, Keyword.TRAMPLE), Subjects.source())));
    }

    private static Condition exactlyAuras(int count) {
        return AmountComparison.exactly(new AttachmentsOnSource(true, false), count);
    }
}
