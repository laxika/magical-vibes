package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.HasAttacker;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardMayPlayThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ONC", collectorNumber = "2")
@CardRegistration(set = "ONC", collectorNumber = "30")
@CardRegistration(set = "ONC", collectorNumber = "38")
public class NeyaliSunsVanguard extends Card {

    public NeyaliSunsVanguard() {
        PermanentAllOfPredicate attackingToken = new PermanentAllOfPredicate(List.of(
                new PermanentIsTokenPredicate(),
                new PermanentIsAttackingPredicate()));
        addStaticEffect(new GrantKeywordEffect(
                Keyword.DOUBLE_STRIKE, Subjects.creaturesYouControl(), attackingToken));
        addTrigger(Triggers.youAttackPlayer(),
                TriggerOptions.DEFAULT.withEventCondition(new HasAttacker(new PermanentIsTokenPredicate())),
                new ExileTopCardMayPlayThisTurnEffect(1, false)
                        .until(Duration.PERMANENT)
                        .playableOnlyIf(Conditions.attackedWithCreaturesThisTurnAtLeast(1,
                                new CardIsTokenPredicate())));
    }
}
