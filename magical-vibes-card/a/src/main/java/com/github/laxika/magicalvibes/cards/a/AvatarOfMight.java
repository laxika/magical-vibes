package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;

@CardRegistration(set = "10E", collectorNumber = "251")
@CardRegistration(set = "PCY", collectorNumber = "109")
public class AvatarOfMight extends Card {

    public AvatarOfMight() {
        // Avatar of Might costs {6} less to cast if an opponent controls at least four more
        // creatures than you.
        addStaticEffect(new ConditionalEffect(
                Conditions.anOpponentHasAtLeastMore(4, PermanentCount.creaturesYouControl()), new ReduceOwnCastCostEffect(new Fixed(6))));
    }
}
