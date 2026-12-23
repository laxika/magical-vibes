package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "MBS", collectorNumber = "101")
public class BrassSquire extends Card {

    public BrassSquire() {
        // {T}: Attach target Equipment you control to target creature you control.
        addActivatedAbility(new ActivatedAbility(
                true,  // requires tap
                null,  // no mana cost
                List.of(new AttachSourceEquipmentToTargetCreatureEffect(Subjects.target(0), Subjects.target(1))),
                "{T}: Attach target Equipment you control to target creature you control.",
                List.of(
                        new ControlledPermanentPredicateTargetFilter(new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT), "Target must be an Equipment you control"),
                        TargetFilters.creatureYouControl()
                ),
                2,  // minTargets
                2   // maxTargets
        ).withAllowSharedTargets());
    }
}
