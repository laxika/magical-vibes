package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DamageMatch;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "INV", collectorNumber = "88")
public class WellLaidPlans extends Card {

    public WellLaidPlans() {
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.allCreatures()).from(new PermanentIsCreaturePredicate())
                .where(DamageMatch.Relation.SHARES_A_COLOR_WITH_RECIPIENT));
    }
}
