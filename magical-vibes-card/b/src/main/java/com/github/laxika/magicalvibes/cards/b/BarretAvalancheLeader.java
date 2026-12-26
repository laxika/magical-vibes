package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FIC", collectorNumber = "79")
@CardRegistration(set = "FIC", collectorNumber = "166")
@CardRegistration(set = "FIC", collectorNumber = "472")
public class BarretAvalancheLeader extends Card {

    public BarretAvalancheLeader() {
        setAllowSharedTargets(true);
        addTrigger(Triggers.enters(Triggers.EQUIPMENT, ObjectRelation.YOU_CONTROL),
                new CreateTokenEffect("Rebel", 2, 2, CardColor.RED,
                        List.of(CardSubtype.REBEL), Set.of(), Set.of()));

        AttachSourceEquipmentToTargetCreatureEffect attach =
                new AttachSourceEquipmentToTargetCreatureEffect(Subjects.target(0), Subjects.target(1));
        target(new ControlledPermanentPredicateTargetFilter(
                new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT),
                "Target must be an Equipment you control"), 0, 1).bindEffect(attach);
        target(new ControlledPermanentPredicateTargetFilter(
                new PermanentHasSubtypePredicate(CardSubtype.REBEL),
                "Target must be a Rebel you control"))
                .addTrigger(Triggers.beginningOfCombat(ActivePlayer.YOU), attach);
    }
}
