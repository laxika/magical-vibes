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

@CardRegistration(set = "RAV", collectorNumber = "281")
@CardRegistration(set = "PC2", collectorNumber = "125")
@CardRegistration(set = "DDG", collectorNumber = "37")
@CardRegistration(set = "PCA", collectorNumber = "125")
@CardRegistration(set = "MM2", collectorNumber = "248")
@CardRegistration(set = "GK1", collectorNumber = "125")
@CardRegistration(set = "IMA", collectorNumber = "247")
@CardRegistration(set = "2X2", collectorNumber = "330")
@CardRegistration(set = "C13", collectorNumber = "322")
@CardRegistration(set = "CMD", collectorNumber = "287")
@CardRegistration(set = "MKC", collectorNumber = "290")
@CardRegistration(set = "C20", collectorNumber = "308")
@CardRegistration(set = "MIC", collectorNumber = "180")
@CardRegistration(set = "C19", collectorNumber = "272")
@CardRegistration(set = "C18", collectorNumber = "281")
@CardRegistration(set = "C16", collectorNumber = "324")
@CardRegistration(set = "C17", collectorNumber = "280")
@CardRegistration(set = "CMA", collectorNumber = "273")
@CardRegistration(set = "ZNC", collectorNumber = "140")
public class SelesnyaSanctuary extends Card {

    public SelesnyaSanctuary() {
        // This land enters tapped.
        addStaticEffect(new EntersTappedEffect());

        // When this land enters, return a land you control to its owner's hand.
        addTrigger(Triggers.enters(ObjectRelation.THIS), ReturnToHandEffect.oneChosenBy(Subjects.you(),
                new PermanentIsLandPredicate(), "a land you control"));

        // {T}: Add {G}{W}.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardManaEffect(ManaColor.GREEN), new AwardManaEffect(ManaColor.WHITE)),
                "{T}: Add {G}{W}."
        ));
    }
}
