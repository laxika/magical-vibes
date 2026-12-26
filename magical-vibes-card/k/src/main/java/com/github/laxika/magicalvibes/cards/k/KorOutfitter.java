package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ZEN", collectorNumber = "21")
@CardRegistration(set = "GN3", collectorNumber = "14")
public class KorOutfitter extends Card {

    public KorOutfitter() {
        setAllowSharedTargets(true);
        MayEffect attach = new MayEffect(
                new AttachSourceEquipmentToTargetCreatureEffect(Subjects.target(0), Subjects.target(1)),
                "Attach target Equipment you control to target creature you control?");
        target(new ControlledPermanentPredicateTargetFilter(
                new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT),
                "Target must be an Equipment you control")).bindEffect(attach);

        target(TargetFilters.creatureYouControl()).addTrigger(Triggers.enters(ObjectRelation.THIS), attach);
    }
}
