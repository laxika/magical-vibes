package com.github.laxika.magicalvibes.cards.r;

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

@CardRegistration(set = "DIS", collectorNumber = "178")
@CardRegistration(set = "DDK", collectorNumber = "74")
@CardRegistration(set = "MM2", collectorNumber = "247")
@CardRegistration(set = "GK2", collectorNumber = "77")
@CardRegistration(set = "IMA", collectorNumber = "245")
@CardRegistration(set = "2X2", collectorNumber = "329")
@CardRegistration(set = "ECC", collectorNumber = "161")
@CardRegistration(set = "C13", collectorNumber = "313")
@CardRegistration(set = "CMD", collectorNumber = "284")
@CardRegistration(set = "AFC", collectorNumber = "257")
@CardRegistration(set = "C20", collectorNumber = "300")
@CardRegistration(set = "C19", collectorNumber = "266")
@CardRegistration(set = "BRC", collectorNumber = "194")
@CardRegistration(set = "C18", collectorNumber = "273")
@CardRegistration(set = "C16", collectorNumber = "315")
@CardRegistration(set = "VOC", collectorNumber = "180")
@CardRegistration(set = "C17", collectorNumber = "270")
@CardRegistration(set = "CMA", collectorNumber = "266")
@CardRegistration(set = "ARC", collectorNumber = "132")
public class RakdosCarnarium extends Card {

    public RakdosCarnarium() {
        addStaticEffect(new EntersTappedEffect());
        addTrigger(Triggers.enters(ObjectRelation.THIS), ReturnToHandEffect.oneChosenBy(Subjects.you(),
                new PermanentIsLandPredicate(), "a land you control"));
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardManaEffect(ManaColor.BLACK), new AwardManaEffect(ManaColor.RED)),
                "{T}: Add {B}{R}."
        ));
    }
}
