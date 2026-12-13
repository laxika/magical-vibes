package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.GraveyardCardThreshold;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "170")
public class EyeOfJace extends Card {

    public EyeOfJace() {
        // At the beginning of your upkeep, surveil 1. Then if there are seven or more cards in your graveyard,
        // sacrifice this artifact, it deals 2 damage to each opponent, and you gain 2 life.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                new SurveilEffect(1),
                new ConditionalEffect(new GraveyardCardThreshold(7, null), SequenceEffect.of(
                        new SacrificeSelfEffect(),
                        DealDamageEffect.to(Subjects.eachOpponent(), 2),
                        new GainLifeEffect(2))));
    }
}
