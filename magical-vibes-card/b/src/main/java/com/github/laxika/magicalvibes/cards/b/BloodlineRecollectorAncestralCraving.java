package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.a.AncestralCraving;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.CreaturesDiedThisTurnAtLeast;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

/** Bloodline Recollector // Ancestral Craving (FRA 49). */
@CardRegistration(set = "FRA", collectorNumber = "49")
public class BloodlineRecollectorAncestralCraving extends Card {

    public BloodlineRecollectorAncestralCraving() {
        setBackFaceCard(new AncestralCraving());
        // At the beginning of each end step, if three or more creatures died this turn, this creature becomes prepared.
        addTrigger(Triggers.endStep(ActivePlayer.ANY),
                TriggerOptions.DEFAULT.withInterveningIf(new CreaturesDiedThisTurnAtLeast(3)),
                new BecomePreparedEffect());
    }

    @Override
    public String getBackFaceClassName() {
        return "AncestralCraving";
    }
}
