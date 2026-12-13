package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.MultiTargetConstraint;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "215")
public class HapatraTheDesertFrost extends Card {

    public HapatraTheDesertFrost() {
        // When Hapatra enters, for each opponent, tap up to one target creature that player controls. Put a stun
        // counter on each of those creatures.
        setMultiTargetConstraint(MultiTargetConstraint.AT_MOST_ONE_PER_CONTROLLER);
        target(TargetFilters.creatureAnOpponentControls(), 0, 99)
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        new TapPermanentsEffect(Subjects.allTargets()),
                        new PutCountersEffect(CounterType.STUN));

        // {2}{U}: Untap target creature.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{U}",
                List.of(new UntapPermanentsEffect(Subjects.target(), new PermanentIsCreaturePredicate())),
                "{2}{U}: Untap target creature.",
                TargetFilters.creature()
        ));
    }
}
