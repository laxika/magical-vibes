package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.EntersTappedEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "RAV", collectorNumber = "275")
@CardRegistration(set = "HOP", collectorNumber = "131")
@CardRegistration(set = "MM2", collectorNumber = "237")
@CardRegistration(set = "GK1", collectorNumber = "98")
@CardRegistration(set = "IMA", collectorNumber = "233")
@CardRegistration(set = "2X2", collectorNumber = "319")
@CardRegistration(set = "C13", collectorNumber = "279")
@CardRegistration(set = "CMD", collectorNumber = "268")
@CardRegistration(set = "C15", collectorNumber = "279")
@CardRegistration(set = "C21", collectorNumber = "282")
@CardRegistration(set = "C16", collectorNumber = "283")
@CardRegistration(set = "MKC", collectorNumber = "251")
@CardRegistration(set = "C20", collectorNumber = "260")
@CardRegistration(set = "C19", collectorNumber = "233")
@CardRegistration(set = "ONC", collectorNumber = "146")
@CardRegistration(set = "C17", collectorNumber = "239")
@CardRegistration(set = "CMA", collectorNumber = "244")
@CardRegistration(set = "CM2", collectorNumber = "239")
@CardRegistration(set = "ZNC", collectorNumber = "122")
public class BorosGarrison extends Card {

    public BorosGarrison() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());

        // When this land enters, return a land you control to its owner's hand.
        addTrigger(Triggers.enters(ObjectRelation.THIS), ReturnToHandEffect.oneChosenBy(Subjects.you(),
                new PermanentIsLandPredicate(), "a land you control"));

        // {T}: Add {R}{W}.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardManaEffect(ManaColor.RED), new AwardManaEffect(ManaColor.WHITE)),
                "{T}: Add {R}{W}."
        ));
    }
}
