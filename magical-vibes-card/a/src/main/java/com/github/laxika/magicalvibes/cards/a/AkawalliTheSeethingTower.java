package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BlockerCountRestrictionEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;

import java.util.Set;

@CardRegistration(set = "LCI", collectorNumber = "220")
@CardRegistration(set = "LCI", collectorNumber = "298")
public class AkawalliTheSeethingTower extends Card {

    public AkawalliTheSeethingTower() {
        Condition descendFour = Conditions.cardsInGraveyardAtLeast(4, new CardIsPermanentPredicate());
        Condition descendEight = Conditions.cardsInGraveyardAtLeast(8, new CardIsPermanentPredicate());

        addStaticEffect(new ConditionalEffect(
                descendFour, new StaticBoostEffect(2, 2, Set.of(), Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                descendFour, new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                descendEight, new StaticBoostEffect(2, 2, Set.of(), Subjects.source())));
        addStaticEffect(new ConditionalEffect(
                descendEight, BlockerCountRestrictionEffect.atMost(1)));
    }
}
