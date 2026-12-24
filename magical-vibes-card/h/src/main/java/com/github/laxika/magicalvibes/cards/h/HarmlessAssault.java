package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "ROE", collectorNumber = "24")
public class HarmlessAssault extends Card {

    public HarmlessAssault() {
        addSpellEffect(PreventDamageEffect.dealtBy(new PermanentIsAttackingPredicate()).combatOnly());
    }
}
