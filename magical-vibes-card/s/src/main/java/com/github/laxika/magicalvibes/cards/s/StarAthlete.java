package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTargetCardPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DSC", collectorNumber = "29")
@CardRegistration(set = "DSC", collectorNumber = "57")
public class StarAthlete extends Card {

    public StarAthlete() {
        addCastingOption(AlternateHandCast.blitz("{3}{R}"));

        target(TargetFilters.nonlandPermanent(), 0, 1)
                .addTrigger(Triggers.attacks(),
                        // "Its controller may sacrifice it. If they don't, …" is "… unless they sacrifice it" (CR 118.12a).
                        UnlessPaysEffect.unlessPays(Subjects.controllerOf(Subjects.target()),
                                new SacrificePermanentCost(new PermanentIsTargetCardPredicate(), "that permanent", false),
                                DealDamageEffect.to(Subjects.controllerOf(Subjects.target()), 5)));
    }
}
