package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.SourcePower;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.ControlledPermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FIN", collectorNumber = "151")
@CardRegistration(set = "FIN", collectorNumber = "388")
@CardRegistration(set = "FIN", collectorNumber = "465")
@CardRegistration(set = "FIN", collectorNumber = "533")
public class RaubahnBullOfAlaMhigo extends Card {

    public RaubahnBullOfAlaMhigo() {
        setAllowSharedTargets(true);
        addTrigger(Triggers.becomesTargetOfOpponentSpellOrAbility(),
                UnlessPaysEffect.counterUnlessPaysLife(new SourcePower()));

        AttachSourceEquipmentToTargetCreatureEffect attach =
                new AttachSourceEquipmentToTargetCreatureEffect(Subjects.target(0), Subjects.target(1));
        target(new ControlledPermanentPredicateTargetFilter(
                new PermanentHasSubtypePredicate(CardSubtype.EQUIPMENT),
                "Target must be an Equipment you control"), 0, 1).bindEffect(attach);
        target(TargetFilters.attackingCreature()).addTrigger(Triggers.attacks(), attach);
    }
}
