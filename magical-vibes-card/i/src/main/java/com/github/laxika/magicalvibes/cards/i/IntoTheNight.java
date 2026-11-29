package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomeNightEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardAnyNumberEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.Fixed;

@CardRegistration(set = "VOW", collectorNumber = "163")
@CardRegistration(set = "DBL", collectorNumber = "430")
public class IntoTheNight extends Card {

    public IntoTheNight() {
        addSpellEffect(new BecomeNightEffect());
        addSpellEffect(SequenceEffect.of(new DiscardAnyNumberEffect(), new DrawCardEffect(new Sum(new AmountThisWay(StepKind.DISCARD), new Fixed(1)))));
    }
}
