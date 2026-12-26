package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "318")
public class ChargingHooligan extends Card {

    public ChargingHooligan() {
        addTrigger(Triggers.attacks(), BoostEffect.self(
                new PermanentCount(new PermanentIsAttackingPredicate(), CountScope.ANY_PLAYER),
                new Fixed(0)),
                new ConditionalEffect(
                Conditions.permanentsOnBattlefieldAtLeast(1, new PermanentAllOfPredicate(List.of(
                        new PermanentHasSubtypePredicate(CardSubtype.RAT), new PermanentIsAttackingPredicate()))),
                new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.source())));
    }
}
