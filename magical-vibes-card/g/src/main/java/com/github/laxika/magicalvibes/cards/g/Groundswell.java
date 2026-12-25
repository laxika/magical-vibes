package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "WWK", collectorNumber = "104")
@CardRegistration(set = "DDP", collectorNumber = "15")
public class Groundswell extends Card {

    public Groundswell() {
        target(TargetFilters.creature()).addSpellEffect(new ConditionalReplacementEffect(
                Conditions.permanentsEnteredThisTurnAtLeast(1, new CardTypePredicate(CardType.LAND)),
                BoostEffect.target(2, 2),
                BoostEffect.target(4, 4)
        ));
    }
}
