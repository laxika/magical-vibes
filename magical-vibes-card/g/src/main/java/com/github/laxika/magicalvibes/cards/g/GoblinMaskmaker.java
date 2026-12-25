package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CostModificationScope;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceCastCostForMatchingSpellsEffect;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MKM", collectorNumber = "130")
public class GoblinMaskmaker extends Card {

    public GoblinMaskmaker() {
        addTrigger(Triggers.attacks(),
                GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                        new ReduceCastCostForMatchingSpellsEffect(new CardTruePredicate(), 1,
                                CostModificationScope.SELF, true)));
    }
}
