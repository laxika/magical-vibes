package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.GainControlOfTargetEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.SourceIsAttacking;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.filter.PermanentBlockingSourcePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "5ED", collectorNumber = "197")
@CardRegistration(set = "CHR", collectorNumber = "39")
@CardRegistration(set = "LEG", collectorNumber = "121")
@CardRegistration(set = "ME3", collectorNumber = "78")
public class TheWretched extends Card {

    public TheWretched() {
        addTrigger(Triggers.endOfCombat(),
                new ConditionalEffect(new SourceIsAttacking(),
                        GainControlOfTargetEffect.of(Subjects.narrowed(Subjects.allCreatures(),
                                new PermanentBlockingSourcePredicate()), Duration.WHILE_SOURCE_ON_BATTLEFIELD)));
    }
}
