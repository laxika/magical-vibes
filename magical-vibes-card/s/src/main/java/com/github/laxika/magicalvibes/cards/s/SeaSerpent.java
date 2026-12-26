package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "5ED", collectorNumber = "118")
@CardRegistration(set = "LEA", collectorNumber = "76")
@CardRegistration(set = "4ED", collectorNumber = "98")
@CardRegistration(set = "SUM", collectorNumber = "78")
@CardRegistration(set = "3ED", collectorNumber = "78")
@CardRegistration(set = "ME4", collectorNumber = "60")
@CardRegistration(set = "2ED", collectorNumber = "77")
@CardRegistration(set = "LEB", collectorNumber = "77")
public class SeaSerpent extends Card {

    public SeaSerpent() {
        // "This creature can't attack unless defending player controls an Island."
        addStaticEffect(CantAttackOrBlockUnlessEffect.attack(
                Conditions.defendingPlayer(new ControlsPermanent(new PermanentHasSubtypePredicate(CardSubtype.ISLAND))),
                "an Island"
        ));

        // "When you control no Islands, sacrifice this creature." â€”
        // State-triggered ability (MTG rule 603.8).
        addTrigger(Triggers.battlefieldHasAtMost(0, new PermanentAllOfPredicate(List.of(
                        new PermanentControlledBySourceControllerPredicate(),
                        new PermanentHasSubtypePredicate(CardSubtype.ISLAND)))),
                new SacrificeSelfEffect());
    }
}
