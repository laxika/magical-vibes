package com.github.laxika.magicalvibes.cards.a;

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

@CardRegistration(set = "DIS", collectorNumber = "170")
@CardRegistration(set = "DDI", collectorNumber = "33")
@CardRegistration(set = "MM2", collectorNumber = "235")
@CardRegistration(set = "GK2", collectorNumber = "25")
@CardRegistration(set = "IMA", collectorNumber = "232")
@CardRegistration(set = "2X2", collectorNumber = "318")
@CardRegistration(set = "M3C", collectorNumber = "319")
@CardRegistration(set = "AFC", collectorNumber = "224")
@CardRegistration(set = "C13", collectorNumber = "274")
@CardRegistration(set = "CMD", collectorNumber = "265")
@CardRegistration(set = "DSC", collectorNumber = "261")
@CardRegistration(set = "MKC", collectorNumber = "249")
@CardRegistration(set = "C20", collectorNumber = "256")
@CardRegistration(set = "C19", collectorNumber = "228")
@CardRegistration(set = "BRC", collectorNumber = "175")
@CardRegistration(set = "C18", collectorNumber = "233")
@CardRegistration(set = "C16", collectorNumber = "282")
@CardRegistration(set = "KHC", collectorNumber = "106")
@CardRegistration(set = "VOC", collectorNumber = "171")
@CardRegistration(set = "CMA", collectorNumber = "239")
@CardRegistration(set = "CM2", collectorNumber = "236")
public class AzoriusChancery extends Card {

    public AzoriusChancery() {
        addStaticEffect(new EntersTappedEffect());
        addTrigger(Triggers.enters(ObjectRelation.THIS), ReturnToHandEffect.oneChosenBy(Subjects.you(),
                new PermanentIsLandPredicate(), "a land you control"));
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardManaEffect(ManaColor.WHITE), new AwardManaEffect(ManaColor.BLUE)),
                "{T}: Add {W}{U}."
        ));
    }
}
