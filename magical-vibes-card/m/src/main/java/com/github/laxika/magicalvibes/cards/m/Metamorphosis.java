package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.AwardAnyColorManaEffect;
import com.github.laxika.magicalvibes.model.effect.ManaSpendRestriction;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;

@CardRegistration(set = "CHR", collectorNumber = "66")
@CardRegistration(set = "ARN", collectorNumber = "51")
public class Metamorphosis extends Card {

    public Metamorphosis() {
        // As an additional cost to cast this spell, sacrifice a creature.
        addCastingCost(SacrificePermanentCost.creature().trackingManaValue());
        // Add X mana of any one color, where X is 1 plus the sacrificed creature's mana value.
        addSpellEffect(new AwardAnyColorManaEffect(
                new Sum(new XValue(), new Fixed(1)), ManaSpendRestriction.CREATURE_SPELL_ONLY, null, false));
    }
}
