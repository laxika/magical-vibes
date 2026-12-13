package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "236")
public class TeyoDiamondbladeMage extends Card {

    public TeyoDiamondbladeMage() {
        // When Teyo enters, target permanent you control gains deathtouch until end of turn.
        // Put a +1/+1 counter on it if it's a creature. Put a loyalty counter on it if it's a planeswalker.
        target(TargetFilters.permanentYouControl())
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        new GrantKeywordEffect(Keyword.DEATHTOUCH, Subjects.target()),
                        new ConditionalEffect(
                                new TargetPermanentMatches(new PermanentIsCreaturePredicate()),
                                new PutCountersEffect(CounterType.PLUS_ONE_PLUS_ONE)),
                        new ConditionalEffect(
                                new TargetPermanentMatches(new PermanentIsPlaneswalkerPredicate()),
                                new PutCountersEffect(CounterType.LOYALTY)));
    }
}
