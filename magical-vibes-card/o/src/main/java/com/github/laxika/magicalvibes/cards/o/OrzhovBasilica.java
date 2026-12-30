package com.github.laxika.magicalvibes.cards.o;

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

@CardRegistration(set = "GPT", collectorNumber = "161")
@CardRegistration(set = "MM2", collectorNumber = "246")
@CardRegistration(set = "GK2", collectorNumber = "49")
@CardRegistration(set = "IMA", collectorNumber = "243")
@CardRegistration(set = "2X2", collectorNumber = "327")
@CardRegistration(set = "C13", collectorNumber = "311")
@CardRegistration(set = "CMD", collectorNumber = "283")
@CardRegistration(set = "C15", collectorNumber = "298")
@CardRegistration(set = "C16", collectorNumber = "314")
@CardRegistration(set = "C21", collectorNumber = "308")
@CardRegistration(set = "C20", collectorNumber = "297")
@CardRegistration(set = "DSC", collectorNumber = "292")
@CardRegistration(set = "AFC", collectorNumber = "253")
@CardRegistration(set = "LCC", collectorNumber = "345")
@CardRegistration(set = "BRC", collectorNumber = "191")
@CardRegistration(set = "C18", collectorNumber = "271")
@CardRegistration(set = "C17", collectorNumber = "268")
@CardRegistration(set = "DRC", collectorNumber = "164")
@CardRegistration(set = "CMA", collectorNumber = "264")
public class OrzhovBasilica extends Card {

    public OrzhovBasilica() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());

        // When this land enters, return a land you control to its owner's hand.
        addTrigger(Triggers.enters(ObjectRelation.THIS), ReturnToHandEffect.oneChosenBy(Subjects.you(),
                new PermanentIsLandPredicate(), "a land you control"));

        // {T}: Add {W}{B}.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardManaEffect(ManaColor.WHITE), new AwardManaEffect(ManaColor.BLACK)),
                "{T}: Add {W}{B}."
        ));
    }
}
