package com.github.laxika.magicalvibes.cards.q;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MH1", collectorNumber = "142")
public class QuakefootCyclops extends Card {

    public QuakefootCyclops() {
        // When this creature enters, up to two target creatures can't block this turn.
        target(TargetFilters.creature(), 0, 2)
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target()));

        // Cycling {1}{R} ({1}{R}, Discard this card: Draw a card.)
        addCycling("{1}{R}");

        // When you cycle this card, target creature can't block this turn.
        target(TargetFilters.creature()).addTrigger(Triggers.youCycleThisCard(),
                ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target()));
    }
}
