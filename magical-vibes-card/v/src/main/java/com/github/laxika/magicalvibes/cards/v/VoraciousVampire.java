package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "RIX", collectorNumber = "91")
public class VoraciousVampire extends Card {

    public VoraciousVampire() {
        // When this creature enters, target Vampire you control gets +1/+1 and gains menace
        // until end of turn.
        target(new ControlledPermanentPredicateTargetFilter(
                new PermanentHasSubtypePredicate(CardSubtype.VAMPIRE),
                "Target must be a Vampire you control"
        ))
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        BoostEffect.targetPermanent(1, 1, null),
                        new GrantKeywordEffect(Keyword.MENACE, Subjects.target()));
    }
}
