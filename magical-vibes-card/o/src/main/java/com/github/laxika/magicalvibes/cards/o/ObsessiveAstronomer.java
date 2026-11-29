package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomeDayAsEntersEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardAnyNumberEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;

@CardRegistration(set = "MID", collectorNumber = "152")
@CardRegistration(set = "DBL", collectorNumber = "152")
public class ObsessiveAstronomer extends Card {

    public ObsessiveAstronomer() {
        addStaticEffect(new BecomeDayAsEntersEffect());
        addTrigger(Triggers.dayBecomesNightOrNightBecomesDay(), SequenceEffect.of(DiscardAnyNumberEffect.upTo(2), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD))));
    }
}
