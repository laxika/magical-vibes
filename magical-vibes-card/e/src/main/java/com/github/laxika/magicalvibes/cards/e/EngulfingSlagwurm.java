package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.TargetToughness;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SOM", collectorNumber = "118")
public class EngulfingSlagwurm extends Card {

    public EngulfingSlagwurm() {
        // "Destroy that creature. You gain life equal to that creature's toughness": the combat opponent is the
        // trigger's untargeted reference; its toughness is read as it is, else as it last existed.
        addTrigger(Triggers.blocks(),
                new DestroyTargetPermanentEffect(), new GainLifeEffect(new TargetToughness()));
        addTrigger(Triggers.becomesBlocked(),
                TriggerOptions.EACH_BLOCKER,
                new DestroyTargetPermanentEffect(), new GainLifeEffect(new TargetToughness()));
    }
}
