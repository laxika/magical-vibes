package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;

@CardRegistration(set = "VOW", collectorNumber = "36")
@CardRegistration(set = "DBL", collectorNumber = "303")
public class SigardasSummons extends Card {

    public SigardasSummons() {
        PermanentHasCountersPredicate hasPlusOnePlusOneCounters =
                new PermanentHasCountersPredicate(CounterType.PLUS_ONE_PLUS_ONE);

        GrantSubtypeEffect areAngels = new GrantSubtypeEffect(
                CardSubtype.ANGEL, Subjects.creaturesYouControl(), false, hasPlusOnePlusOneCounters);
        addStaticEffect(areAngels);
        addStaticEffect(new SetBasePowerToughnessEffect(
                4, 4, Subjects.creaturesYouControl(), hasPlusOnePlusOneCounters).partOfSameAbilityAs(areAngels));
        addStaticEffect(new GrantKeywordEffect(
                Keyword.FLYING, Subjects.creaturesYouControl(), hasPlusOnePlusOneCounters)
                .partOfSameAbilityAs(areAngels));
    }
}
