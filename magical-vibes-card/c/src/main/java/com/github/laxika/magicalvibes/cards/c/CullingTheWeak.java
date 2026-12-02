package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

@CardRegistration(set = "EXO", collectorNumber = "55")
@CardRegistration(set = "MB2", collectorNumber = "40")
@CardRegistration(set = "SLD", collectorNumber = "883")
@CardRegistration(set = "SLD", collectorNumber = "1818")
@CardRegistration(set = "SOA", collectorNumber = "27")
public class CullingTheWeak extends Card {

    public CullingTheWeak() {
        addCastingCost(SacrificePermanentCost.creature());
        addSpellEffect(new AwardManaEffect(ManaColor.BLACK, 4));
    }
}
