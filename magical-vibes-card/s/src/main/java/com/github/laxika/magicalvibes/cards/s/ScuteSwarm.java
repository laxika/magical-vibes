package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanentCount;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenCopyOfTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "ZNR", collectorNumber = "203")
@CardRegistration(set = "NCC", collectorNumber = "310")
@CardRegistration(set = "DSC", collectorNumber = "197")
@CardRegistration(set = "SLZ", collectorNumber = "84")
@CardRegistration(set = "SLZ", collectorNumber = "205")
@CardRegistration(set = "SLZ", collectorNumber = "326")
@CardRegistration(set = "M3C", collectorNumber = "245")
@CardRegistration(set = "OTC", collectorNumber = "205")
public class ScuteSwarm extends Card {

    public ScuteSwarm() {
        addTrigger(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL),
                new ConditionalReplacementEffect(
                        new ControlsPermanentCount(6, new PermanentIsLandPredicate()),
                        new CreateTokenEffect("Insect", 1, 1, CardColor.GREEN,
                                List.of(CardSubtype.INSECT), Set.of(), Set.of()),
                        CreateTokenCopyOfTargetPermanentEffect.sourceCopy()));
    }
}
