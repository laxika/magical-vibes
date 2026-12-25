package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "FDN", collectorNumber = "202")
@CardRegistration(set = "SOK", collectorNumber = "102")
@CardRegistration(set = "HA1", collectorNumber = "12")
public class HidetsugusSecondRite extends Card {

    public HidetsugusSecondRite() {
        addSpellEffect(new ConditionalEffect(
                Conditions.targetPlayer(AmountComparison.exactly(new ControllerLifeTotal(), 10)),
                DealDamageEffect.to(Subjects.targetPlayer(), 10)));
    }
}
