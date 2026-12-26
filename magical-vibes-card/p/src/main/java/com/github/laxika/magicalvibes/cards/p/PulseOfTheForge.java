package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;

@CardRegistration(set = "DST", collectorNumber = "66")
public class PulseOfTheForge extends Card {

    public PulseOfTheForge() {
        addSpellEffect(DealDamageEffect.toTargetPlayerOrPlaneswalker(4));
        addSpellEffect(new ConditionalEffect(
                Conditions.targetPlayerHasMore(new ControllerLifeTotal()), ReturnToHandEffect.selfSpell()));
    }
}
