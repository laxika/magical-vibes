package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.FixedIfCondition;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasCountersPredicate;

@CardRegistration(set = "KTK", collectorNumber = "103")
public class BringLow extends Card {

    public BringLow() {
        addSpellEffect(DealDamageEffect.toTargetCreature(new FixedIfCondition(
                new TargetPermanentMatches(new PermanentHasCountersPredicate(CounterType.PLUS_ONE_PLUS_ONE)), 5, 3)));
    }
}
