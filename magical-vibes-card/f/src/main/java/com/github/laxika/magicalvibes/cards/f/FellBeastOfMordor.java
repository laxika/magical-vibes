package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CountersOnSource;
import com.github.laxika.magicalvibes.model.amount.DeterminedOnce;
import com.github.laxika.magicalvibes.model.effect.DevourEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LTC", collectorNumber = "513")
@CardRegistration(set = "LTC", collectorNumber = "557")
public class FellBeastOfMordor extends Card {

    public FellBeastOfMordor() {
        addStaticEffect(new DevourEffect(1));

        var targetOpponent = new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent");
        DeterminedOnce counters = new DeterminedOnce(new CountersOnSource(CounterType.PLUS_ONE_PLUS_ONE));
        var loseLife = new LoseLifeEffect(counters, Subjects.targetPlayer());
        var gainLife = new GainLifeEffect(counters);

        target(targetOpponent)
                .addTrigger(Triggers.enters(ObjectRelation.THIS), loseLife, gainLife)
                .addTrigger(Triggers.attacks(), loseLife, gainLife);
    }
}
