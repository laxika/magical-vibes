package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;

@CardRegistration(set = "DST", collectorNumber = "11")
public class PulseOfTheFields extends Card {

    public PulseOfTheFields() {
        addSpellEffect(new GainLifeEffect(4));
        addSpellEffect(new ConditionalEffect(
                Conditions.anOpponentHasMore(new ControllerLifeTotal()), ReturnToHandEffect.selfSpell()));
    }
}
