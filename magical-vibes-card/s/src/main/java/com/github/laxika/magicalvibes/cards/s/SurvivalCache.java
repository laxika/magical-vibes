package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.ControllerLifeTotal;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;

@CardRegistration(set = "ROE", collectorNumber = "48")
@CardRegistration(set = "IMA", collectorNumber = "34")
@CardRegistration(set = "C13", collectorNumber = "23")
public class SurvivalCache extends Card {

    public SurvivalCache() {
        addSpellEffect(new GainLifeEffect(2));
        addSpellEffect(new ConditionalEffect(
                Conditions.anOpponentHasLess(new ControllerLifeTotal()), new DrawCardEffect(1)));
    }
}
