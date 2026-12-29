package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

@CardRegistration(set = "VIS", collectorNumber = "79")
@CardRegistration(set = "DD2", collectorNumber = "55")
@CardRegistration(set = "PD2", collectorNumber = "26")
@CardRegistration(set = "VMA", collectorNumber = "159")
@CardRegistration(set = "JVC", collectorNumber = "55")
@CardRegistration(set = "DMR", collectorNumber = "119")
public class Fireblast extends Card {

    public Fireblast() {
        // You may sacrifice two Mountains rather than pay this spell's mana cost.
        addCastingOption(new AlternateHandCast(List.of(
                SacrificePermanentCost.of(2, new PermanentHasSubtypePredicate(CardSubtype.MOUNTAIN), "Mountains"))));

        // Fireblast deals 4 damage to any target.
        addSpellEffect(DealDamageEffect.toAnyTarget(4));
    }
}
