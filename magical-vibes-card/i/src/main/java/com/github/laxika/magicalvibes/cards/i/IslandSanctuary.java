package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.DuringYourDrawStep;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreaturesCantAttackControllerUntilNextTurnEffect;
import com.github.laxika.magicalvibes.model.effect.DrawReplacementEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasKeywordPredicate;

import java.util.List;

@CardRegistration(set = "4ED", collectorNumber = "31")
@CardRegistration(set = "5ED", collectorNumber = "39")
@CardRegistration(set = "SUM", collectorNumber = "25")
@CardRegistration(set = "3ED", collectorNumber = "25")
@CardRegistration(set = "ME4", collectorNumber = "15")
@CardRegistration(set = "2ED", collectorNumber = "26")
@CardRegistration(set = "LEA", collectorNumber = "25")
@CardRegistration(set = "LEB", collectorNumber = "26")
public class IslandSanctuary extends Card {

    public IslandSanctuary() {
        addStaticEffect(new ConditionalEffect(new DuringYourDrawStep(), DrawReplacementEffect.mayInstead(
                CreaturesCantAttackControllerUntilNextTurnEffect.exceptBy(new PermanentAnyOfPredicate(List.of(
                        new PermanentHasKeywordPredicate(Keyword.FLYING),
                        new PermanentHasKeywordPredicate(Keyword.ISLANDWALK)))))));
    }
}
