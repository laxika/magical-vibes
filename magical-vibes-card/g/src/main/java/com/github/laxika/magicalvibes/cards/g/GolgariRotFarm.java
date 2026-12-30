package com.github.laxika.magicalvibes.cards.g;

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

@CardRegistration(set = "RAV", collectorNumber = "278")
@CardRegistration(set = "DDJ", collectorNumber = "80")
@CardRegistration(set = "MM2", collectorNumber = "243")
@CardRegistration(set = "GK1", collectorNumber = "74")
@CardRegistration(set = "IMA", collectorNumber = "236")
@CardRegistration(set = "2X2", collectorNumber = "324")
@CardRegistration(set = "ECC", collectorNumber = "151")
@CardRegistration(set = "C13", collectorNumber = "291")
@CardRegistration(set = "CMD", collectorNumber = "275")
@CardRegistration(set = "C15", collectorNumber = "287")
@CardRegistration(set = "C21", collectorNumber = "291")
@CardRegistration(set = "DSC", collectorNumber = "279")
@CardRegistration(set = "TDC", collectorNumber = "368")
@CardRegistration(set = "C20", collectorNumber = "277")
@CardRegistration(set = "BLC", collectorNumber = "308")
@CardRegistration(set = "C19", collectorNumber = "248")
@CardRegistration(set = "C18", collectorNumber = "249")
@CardRegistration(set = "C16", collectorNumber = "298")
@CardRegistration(set = "KHC", collectorNumber = "112")
@CardRegistration(set = "CMA", collectorNumber = "253")
@CardRegistration(set = "CM2", collectorNumber = "254")
public class GolgariRotFarm extends Card {

    public GolgariRotFarm() {
        addStaticEffect(new EntersTappedEffect());
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ReturnToHandEffect.oneChosenBy(Subjects.you(), new PermanentIsLandPredicate(), "a land you control"));
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardManaEffect(ManaColor.BLACK), new AwardManaEffect(ManaColor.GREEN)),
                "{T}: Add {B}{G}."
        ));
    }
}
