package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.TargetManaValue;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTargetCardPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DSC", collectorNumber = "164")
@CardRegistration(set = "C18", collectorNumber = "21")
public class EnchantersBane extends Card {

    public EnchantersBane() {
        // The target enchantment, not this one, deals the damage (CR 608.2h).
        target(TargetFilters.enchantment()).addTrigger(Triggers.endStep(ActivePlayer.YOU),
                UnlessPaysEffect.unlessPays(Subjects.controllerOf(Subjects.target()),
                        new SacrificePermanentCost(new PermanentIsTargetCardPredicate(), "that enchantment", false),
                        DealDamageEffect.to(Subjects.controllerOf(Subjects.target()), new TargetManaValue())
                                .dealtBy(Subjects.target())));
    }
}
