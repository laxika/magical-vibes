package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "RAV", collectorNumber = "224")
public class RaziasPurification extends Card {

    public RaziasPurification() {
        addSpellEffect(ChoosePermanentsEffect.eachChooses(Subjects.eachPlayer(), 3, Subjects.allPermanents(),
                "three permanents"));
        addSpellEffect(new SacrificeSelfEffect(
                Subjects.except(Subjects.allPermanents(), Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachPlayer()));
    }
}
