package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "278")
public class VraskaTheCuttingGlare extends Card {

    public VraskaTheCuttingGlare() {
        // When Vraska enters, if you control six or more lands, destroy target permanent an opponent controls.
        // They create a Treasure token.
        target(TargetFilters.permanentAnOpponentControls())
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        TriggerOptions.DEFAULT.withInterveningIf(
                                Conditions.controlsAtLeast(6, new PermanentIsLandPredicate())),
                        new DestroyTargetPermanentEffect(),
                        CreateTokenEffect.ofTreasureToken(1).forController(Subjects.controllerOf(Subjects.target())));
    }
}
