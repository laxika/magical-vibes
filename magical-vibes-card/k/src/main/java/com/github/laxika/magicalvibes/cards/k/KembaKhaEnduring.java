package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEquippedPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ONE", collectorNumber = "19")
public class KembaKhaEnduring extends Card {

    public KembaKhaEnduring() {
        target(new ControlledPermanentPredicateTargetFilter(
                new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT),
                "Target must be an Equipment you control"), 0, 1)
                .addTrigger(Triggers.enters(
                                new PermanentHasSubtypePredicate(CardSubtype.CAT),
                                ObjectRelation.THIS_OR_ANOTHER_YOU_CONTROL),
                        AttachSourceEquipmentToTargetCreatureEffect.targetEquipmentToTriggeringOrSource());

        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.creaturesYouControl(),
                new PermanentIsEquippedPredicate()));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{3}{W}{W}",
                List.of(CreateTokenEffect.creature("Cat", 2, 2, CardColor.WHITE, CardSubtype.CAT)),
                "Create a 2/2 white Cat creature token."
        ));
    }
}
