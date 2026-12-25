package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.DamageDealtTrigger.Recipient;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LGN", collectorNumber = "84")
@CardRegistration(set = "SLD", collectorNumber = "635")
public class ToxinSliver extends Card {

    public ToxinSliver() {
        addTrigger(Triggers.sourceDealsDamage(ObjectRelation.ANY).withFilter(Triggers.CREATURE)
                        .to(Recipient.permanent(ObjectRelation.ANY, Triggers.CREATURE))
                        .withFilter(new PermanentHasSubtypePredicate(CardSubtype.SLIVER))
                        .withCombatDamageOnly(),
                new DestroyTargetPermanentEffect(Subjects.triggering(), true));
    }
}
