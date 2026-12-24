package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.SpellCastTimingRestriction;

@CardRegistration(set = "PTK", collectorNumber = "136")
@CardRegistration(set = "ME3", collectorNumber = "122")
public class HeavyFog extends Card {

    public HeavyFog() {
        // Cast only during the declare attackers step and only if you've been attacked this step.
        setSpellCastTimingRestriction(SpellCastTimingRestriction.DECLARE_ATTACKERS_IF_ATTACKED);

        // Prevent all damage that would be dealt to you this turn by attacking creatures.
        addSpellEffect(PreventDamageEffect.toYou().from(new PermanentIsAttackingPredicate()));
    }
}
