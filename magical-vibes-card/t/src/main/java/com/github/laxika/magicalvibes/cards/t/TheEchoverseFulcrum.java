package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "169")
public class TheEchoverseFulcrum extends Card {

    public TheEchoverseFulcrum() {
        // When this enters, draw a card, then discard a card.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new DrawCardEffect(1),
                new DiscardEffect(1, Subjects.you()));

        // {5}, {T}, Exile this: Destroy all creatures. Activate only as a sorcery.
        addActivatedAbility(new ActivatedAbility(
                true,
                "{5}",
                List.of(new ExileSelfCost(), DestroyTargetPermanentEffect.all(new PermanentIsCreaturePredicate())),
                "{5}, {T}, Exile The Echoverse Fulcrum: Destroy all creatures. Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }
}
