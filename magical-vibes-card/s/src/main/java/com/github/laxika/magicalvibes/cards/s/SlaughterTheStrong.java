package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "RIX", collectorNumber = "22")
@CardRegistration(set = "TDC", collectorNumber = "131")
public class SlaughterTheStrong extends Card {

    public SlaughterTheStrong() {
        addSpellEffect(ChoosePermanentsEffect.eachChoosesAnyNumber(Subjects.eachPlayer(), Subjects.allCreatures(),
                        "any number of creatures")
                .withTotalPowerAtMost(4));
        addSpellEffect(new SacrificeSelfEffect(
                Subjects.except(Subjects.allCreatures(), Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachPlayer()));
    }
}
