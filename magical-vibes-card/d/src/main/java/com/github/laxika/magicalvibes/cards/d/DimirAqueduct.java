package com.github.laxika.magicalvibes.cards.d;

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

@CardRegistration(set = "RAV", collectorNumber = "276")
@CardRegistration(set = "PC2", collectorNumber = "116")
@CardRegistration(set = "PCA", collectorNumber = "116")
@CardRegistration(set = "MM2", collectorNumber = "239")
@CardRegistration(set = "GK1", collectorNumber = "23")
@CardRegistration(set = "IMA", collectorNumber = "234")
@CardRegistration(set = "2X2", collectorNumber = "322")
@CardRegistration(set = "CMD", collectorNumber = "270")
@CardRegistration(set = "DSC", collectorNumber = "270")
@CardRegistration(set = "MKC", collectorNumber = "258")
@CardRegistration(set = "AFC", collectorNumber = "234")
@CardRegistration(set = "OTC", collectorNumber = "288")
@CardRegistration(set = "C20", collectorNumber = "270")
@CardRegistration(set = "MIC", collectorNumber = "172")
@CardRegistration(set = "C19", collectorNumber = "239")
@CardRegistration(set = "BRC", collectorNumber = "182")
@CardRegistration(set = "WOC", collectorNumber = "158")
@CardRegistration(set = "C18", collectorNumber = "242")
@CardRegistration(set = "C16", collectorNumber = "290")
@CardRegistration(set = "C17", collectorNumber = "245")
@CardRegistration(set = "CM2", collectorNumber = "245")
@CardRegistration(set = "ZNC", collectorNumber = "126")
public class DimirAqueduct extends Card {

    public DimirAqueduct() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());

        // When this land enters, return a land you control to its owner's hand.
        addTrigger(Triggers.enters(ObjectRelation.THIS), ReturnToHandEffect.oneChosenBy(Subjects.you(),
                new PermanentIsLandPredicate(), "a land you control"));

        // {T}: Add {U}{B}.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardManaEffect(ManaColor.BLUE), new AwardManaEffect(ManaColor.BLACK)),
                "{T}: Add {U}{B}."
        ));
    }
}
