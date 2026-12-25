package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "SOS", collectorNumber = "51")
public class Fractalize extends Card {

    public Fractalize() {
        // Until end of turn, target creature becomes a green and blue Fractal with base power
        // and toughness each equal to X plus 1.
        target(TargetFilters.creature())
                .addSpellEffect(BecomeColorsEffect.of(CardColor.GREEN, Subjects.target(), Duration.UNTIL_END_OF_TURN))
                .addSpellEffect(BecomeColorsEffect.inAddition(CardColor.BLUE, Subjects.target(), Duration.UNTIL_END_OF_TURN))
                .addSpellEffect(GrantStaticEffectToPermanentsEffect.untilEndOfTurn(
                        GrantSubtypeEffect.becomes(CardSubtype.FRACTAL), Subjects.target()))
                .addSpellEffect(new SetBasePowerToughnessToAmountEffect(
                        new Sum(new Fixed(1), new XValue()), new Sum(new Fixed(1), new XValue()),
                        Subjects.target()));
    }
}
