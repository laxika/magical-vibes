package com.github.laxika.magicalvibes.cards.s;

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

@CardRegistration(set = "DIS", collectorNumber = "180")
@CardRegistration(set = "MM2", collectorNumber = "249")
@CardRegistration(set = "GK2", collectorNumber = "131")
@CardRegistration(set = "IMA", collectorNumber = "249")
@CardRegistration(set = "2X2", collectorNumber = "331")
@CardRegistration(set = "CMD", collectorNumber = "288")
@CardRegistration(set = "C15", collectorNumber = "305")
@CardRegistration(set = "C16", collectorNumber = "326")
@CardRegistration(set = "C21", collectorNumber = "317")
@CardRegistration(set = "DSC", collectorNumber = "298")
@CardRegistration(set = "MKC", collectorNumber = "293")
@CardRegistration(set = "AFC", collectorNumber = "260")
@CardRegistration(set = "C20", collectorNumber = "311")
@CardRegistration(set = "C19", collectorNumber = "274")
@CardRegistration(set = "C18", collectorNumber = "282")
@CardRegistration(set = "CM2", collectorNumber = "267")
public class SimicGrowthChamber extends Card {

    public SimicGrowthChamber() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());

        // When this land enters, return a land you control to its owner's hand.
        addTrigger(Triggers.enters(ObjectRelation.THIS), ReturnToHandEffect.oneChosenBy(Subjects.you(),
                new PermanentIsLandPredicate(), "a land you control"));

        // {T}: Add {G}{U}.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardManaEffect(ManaColor.GREEN), new AwardManaEffect(ManaColor.BLUE)),
                "{T}: Add {G}{U}."
        ));
    }
}
