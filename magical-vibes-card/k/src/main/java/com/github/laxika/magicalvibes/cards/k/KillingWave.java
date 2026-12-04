package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.PayLifeCost;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "INR", collectorNumber = "121")
@CardRegistration(set = "INR", collectorNumber = "386")
@CardRegistration(set = "AVR", collectorNumber = "111")
public class KillingWave extends Card {

    public KillingWave() {
        // Each player in APNAP order chooses which of their creatures to pay X life for, then each pays once and the
        // rest are sacrificed together (its rulings).
        addSpellEffect(ChoosePermanentsEffect.eachChoosesWhichToPayFor(Subjects.eachPlayer(), Subjects.allCreatures(),
                PayLifeCost.x(), "any number of creatures"));
        addSpellEffect(new SacrificeSelfEffect(
                Subjects.except(Subjects.allCreatures(), Subjects.thisWay(StepKind.CHOOSE)), Subjects.eachPlayer()));
    }
}
