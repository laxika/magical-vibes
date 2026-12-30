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

@CardRegistration(set = "GPT", collectorNumber = "158")
@CardRegistration(set = "HOP", collectorNumber = "134")
@CardRegistration(set = "PC2", collectorNumber = "119")
@CardRegistration(set = "PCA", collectorNumber = "119")
@CardRegistration(set = "MM2", collectorNumber = "244")
@CardRegistration(set = "GK2", collectorNumber = "104")
@CardRegistration(set = "IMA", collectorNumber = "239")
@CardRegistration(set = "2X2", collectorNumber = "325")
@CardRegistration(set = "ECC", collectorNumber = "152")
@CardRegistration(set = "CMD", collectorNumber = "276")
@CardRegistration(set = "MKC", collectorNumber = "265")
@CardRegistration(set = "AFC", collectorNumber = "243")
@CardRegistration(set = "C20", collectorNumber = "279")
@CardRegistration(set = "BLC", collectorNumber = "310")
@CardRegistration(set = "C19", collectorNumber = "250")
@CardRegistration(set = "NEC", collectorNumber = "170")
@CardRegistration(set = "C18", collectorNumber = "252")
@CardRegistration(set = "C16", collectorNumber = "300")
@CardRegistration(set = "ZNC", collectorNumber = "131")
public class GruulTurf extends Card {

    public GruulTurf() {
        addStaticEffect(new EntersTappedEffect());

        addTrigger(Triggers.enters(ObjectRelation.THIS), ReturnToHandEffect.oneChosenBy(Subjects.you(),
                new PermanentIsLandPredicate(), "a land you control"));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardManaEffect(ManaColor.RED), new AwardManaEffect(ManaColor.GREEN)),
                "{T}: Add {R}{G}."
        ));
    }
}
