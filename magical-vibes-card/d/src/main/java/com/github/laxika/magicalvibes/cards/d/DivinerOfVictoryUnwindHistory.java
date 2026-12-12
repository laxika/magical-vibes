package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.u.UnwindHistory;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

/** Diviner of Victory // Unwind History (FRA 28). */
@CardRegistration(set = "FRA", collectorNumber = "28")
public class DivinerOfVictoryUnwindHistory extends Card {

    public DivinerOfVictoryUnwindHistory() {
        setBackFaceCard(new UnwindHistory());
        addStaticEffect(new BecomePreparedEffect());
        addTrigger(List.of(Triggers.youScry(), Triggers.youSurveil()), BoostEffect.self(1, 1));
    }

    @Override
    public String getBackFaceClassName() {
        return "UnwindHistory";
    }
}
