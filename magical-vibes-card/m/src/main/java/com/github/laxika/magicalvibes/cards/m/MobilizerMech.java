package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CrewCost;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "NEO", collectorNumber = "65")
public class MobilizerMech extends Card {

    public MobilizerMech() {
        PermanentPredicate otherVehicle = new PermanentAllOfPredicate(List.of(
                new PermanentHasSubtypePredicate(CardSubtype.VEHICLE),
                new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())
        ));
        target(new ControlledPermanentPredicateTargetFilter(
                otherVehicle,
                "Target must be another Vehicle you control"
        ), 0, 1).addTrigger(Triggers.becomesCrewed(),
                new AnimatePermanentsEffect(null, null, List.of(), Set.of(), null, Set.of(),
                        Subjects.target(), Duration.UNTIL_END_OF_TURN, null).asArtifactCreature());

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(new CrewCost(3), AnimatePermanentsEffect.crew()),
                "Crew 3"
        ));
    }
}
