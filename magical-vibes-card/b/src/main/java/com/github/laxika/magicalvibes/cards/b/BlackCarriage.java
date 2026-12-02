package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DoesntUntapEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;

import java.util.List;

@CardRegistration(set = "HML", collectorNumber = "42")
public class BlackCarriage extends Card {

    public BlackCarriage() {
        // Trample (keyword from Scryfall)

        // This creature doesn't untap during your untap step.
        addStaticEffect(DoesntUntapEffect.self());

        // Sacrifice a creature: Untap this creature. Activate only during your upkeep.
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        SacrificePermanentCost.creature(),
                        new UntapPermanentsEffect(Subjects.source())
                ),
                "Sacrifice a creature: Untap this creature. Activate only during your upkeep.",
                ActivationTimingRestriction.ONLY_DURING_YOUR_UPKEEP
        ));
    }
}
