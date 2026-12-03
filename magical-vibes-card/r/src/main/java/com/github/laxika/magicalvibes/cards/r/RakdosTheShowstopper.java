package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.FlipUntilLoseEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import java.util.List;
import java.util.Set;

@CardRegistration(set = "RNA", collectorNumber = "199")
public class RakdosTheShowstopper extends Card {

    public RakdosTheShowstopper() {
        // Every coin is flipped before any creature is destroyed, and the tails creatures are destroyed at the same
        // time (its rulings); only heads or tails matters, so no one wins these flips.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                FlipUntilLoseEffect.headsOrTailsForEach(Subjects.controlledBy(Subjects.eachPlayer(),
                        new PermanentAllOfPredicate(List.of(
                                new PermanentIsCreaturePredicate(),
                                new PermanentNotPredicate(new PermanentHasAnySubtypePredicate(
                                        Set.of(CardSubtype.DEMON, CardSubtype.DEVIL, CardSubtype.IMP))))))),
                new DestroyTargetPermanentEffect(Subjects.flippedFor(false)));
    }
}
