package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedDuringControllersLastTurn;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DoesntUntapEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

@CardRegistration(set = "4ED", collectorNumber = "199")
@CardRegistration(set = "DRK", collectorNumber = "67")
public class GoblinRockSled extends Card {

    public GoblinRockSled() {
        // This creature doesn't untap during your untap step if it attacked during your last turn.
        addStaticEffect(new ConditionalEffect(
                new SourceAttackedDuringControllersLastTurn(), DoesntUntapEffect.self()));

        // This creature can't attack unless defending player controls a Mountain.
        addStaticEffect(CantAttackOrBlockUnlessEffect.attack(
                Conditions.defendingPlayer(new ControlsPermanent(new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN))),
                "a Mountain"
        ));
    }
}
