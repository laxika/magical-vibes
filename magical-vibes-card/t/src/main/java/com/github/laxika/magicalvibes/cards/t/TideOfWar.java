package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.FlipCoinWinEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBlockedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBlockingPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "CHK", collectorNumber = "194")
public class TideOfWar extends Card {

    public TideOfWar() {
        // Whenever one or more creatures block, flip a coin. If you win the flip, each blocking
        // creature is sacrificed by its controller. If you lose the flip, each blocked creature is
        // sacrificed by its controller.
        addTrigger(Triggers.creaturesBlock(), new FlipCoinWinEffect(
                new SacrificeSelfEffect(
                        Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsBlockingPredicate()),
                        Subjects.eachPlayer()),
                new SacrificeSelfEffect(
                        Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsBlockedPredicate()),
                        Subjects.eachPlayer())));
    }
}
