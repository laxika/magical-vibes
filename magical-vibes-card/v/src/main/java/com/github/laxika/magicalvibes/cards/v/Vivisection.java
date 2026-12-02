package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

@CardRegistration(set = "MBS", collectorNumber = "38")
@CardRegistration(set = "MID", collectorNumber = "83")
@CardRegistration(set = "DBL", collectorNumber = "83")
public class Vivisection extends Card {

    public Vivisection() {
        addCastingCost(SacrificePermanentCost.creature());
        addSpellEffect(new DrawCardEffect(3));
    }
}
