package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.TargetPower;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.TargetPredicates;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledBySourceControllerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "CON", collectorNumber = "20")
@CardRegistration(set = "UMA", collectorNumber = "41")
@CardRegistration(set = "C13", collectorNumber = "26")
@CardRegistration(set = "TDC", collectorNumber = "139")
public class WallOfReverence extends Card {

    public WallOfReverence() {
        // Defender, flying (keywords, auto-loaded).
        // At the beginning of your end step, you may gain life equal to the power of
        // target creature you control.
        target(new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentControlledBySourceControllerPredicate()
                )),
                "Target must be a creature you control"
        )).addTrigger(Triggers.endStep(ActivePlayer.YOU), new MayEffect(
                new GainLifeEffect(new TargetPower(), TargetPredicates.creature()),
                "Gain life equal to the power of target creature you control?"
        ));
    }
}
