package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "ISD", collectorNumber = "10")
@CardRegistration(set = "SIS", collectorNumber = "4")
@CardRegistration(set = "C19", collectorNumber = "62")
@CardRegistration(set = "C17", collectorNumber = "59")
public class DivineReckoning extends Card {

    public DivineReckoning() {
        addSpellEffect(ChoosePermanentsEffect.eachChoosesOne(
                Subjects.eachPlayer(), Subjects.allCreatures(), "a creature"));
        addSpellEffect(DestroyTargetPermanentEffect.sparing(
                new PermanentIsCreaturePredicate(), Subjects.thisWay(StepKind.CHOOSE)));
        addCastingOption(new FlashbackCast("{5}{W}{W}"));
    }
}
