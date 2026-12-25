package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "KHM", collectorNumber = "237")
@CardRegistration(set = "KHM", collectorNumber = "368")
public class CosmosElixir extends Card {

    public CosmosElixir() {
        Condition condition = Conditions.lifeAboveStartingLifeAtLeast(1);
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                new ConditionalReplacementEffect(condition, new GainLifeEffect(2), new DrawCardEffect()));
    }
}
