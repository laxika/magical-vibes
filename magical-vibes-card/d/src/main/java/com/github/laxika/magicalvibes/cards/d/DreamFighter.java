package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PhaseOutEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MIR", collectorNumber = "63")
public class DreamFighter extends Card {

    public DreamFighter() {
        // Whenever this creature blocks or becomes blocked by a creature, this creature and that creature phase out.
        // "That creature" is the trigger's: the attacker it blocks, or each blocker in turn.
        PhaseOutEffect phaseOut = new PhaseOutEffect(Subjects.allOf(Subjects.source(), Subjects.triggering()));
        addTrigger(Triggers.blocks(), phaseOut);
        addTrigger(Triggers.becomesBlocked(), TriggerOptions.EACH_BLOCKER, phaseOut);
    }
}
