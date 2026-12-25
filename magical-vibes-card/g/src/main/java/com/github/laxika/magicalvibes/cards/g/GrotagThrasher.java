package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "WWK", collectorNumber = "83")
public class GrotagThrasher extends Card {

    public GrotagThrasher() {
        target(TargetFilters.creature()).addTrigger(Triggers.attacks(),
                ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBlockEffect(), Subjects.target()));
    }
}
