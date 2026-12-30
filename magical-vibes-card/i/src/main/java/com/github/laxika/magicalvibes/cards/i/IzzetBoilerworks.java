package com.github.laxika.magicalvibes.cards.i;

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

@CardRegistration(set = "GPT", collectorNumber = "159")
@CardRegistration(set = "DDJ", collectorNumber = "34")
@CardRegistration(set = "MM2", collectorNumber = "245")
@CardRegistration(set = "GK1", collectorNumber = "47")
@CardRegistration(set = "IMA", collectorNumber = "241")
@CardRegistration(set = "2X2", collectorNumber = "326")
@CardRegistration(set = "C13", collectorNumber = "296")
@CardRegistration(set = "C15", collectorNumber = "290")
@CardRegistration(set = "CMD", collectorNumber = "278")
@CardRegistration(set = "M3C", collectorNumber = "350")
@CardRegistration(set = "C21", collectorNumber = "294")
@CardRegistration(set = "OTC", collectorNumber = "302")
@CardRegistration(set = "C20", collectorNumber = "283")
@CardRegistration(set = "C19", collectorNumber = "252")
@CardRegistration(set = "BRC", collectorNumber = "188")
@CardRegistration(set = "C18", collectorNumber = "256")
@CardRegistration(set = "C17", collectorNumber = "256")
@CardRegistration(set = "C16", collectorNumber = "302")
public class IzzetBoilerworks extends Card {

    public IzzetBoilerworks() {
        addStaticEffect(new EntersTappedEffect());
        addTrigger(Triggers.enters(ObjectRelation.THIS), ReturnToHandEffect.oneChosenBy(Subjects.you(),
                new PermanentIsLandPredicate(), "a land you control"));
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new AwardManaEffect(ManaColor.BLUE), new AwardManaEffect(ManaColor.RED)),
                "{T}: Add {U}{R}."
        ));
    }
}
