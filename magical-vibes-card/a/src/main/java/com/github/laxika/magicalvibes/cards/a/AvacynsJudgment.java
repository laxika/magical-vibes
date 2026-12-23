package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.MadnessCast;
import com.github.laxika.magicalvibes.model.amount.FixedIfCondition;
import com.github.laxika.magicalvibes.model.amount.Min;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.CastForMadnessCost;
import com.github.laxika.magicalvibes.model.effect.DealDividedDamageEffect;

@CardRegistration(set = "SOI", collectorNumber = "145")
@CardRegistration(set = "SIR", collectorNumber = "142")
@CardRegistration(set = "C19", collectorNumber = "134")
@CardRegistration(set = "VOC", collectorNumber = "142")
public class AvacynsJudgment extends Card {

    public AvacynsJudgment() {
        // X if the madness cost was paid, whatever X the cast announced otherwise.
        addSpellEffect(DealDividedDamageEffect.chosenAmongAnyTargets(new Sum(
                new FixedIfCondition(new CastForMadnessCost(), 0, 2),
                new Min(new XValue(), new FixedIfCondition(new CastForMadnessCost(), Integer.MAX_VALUE, 0)))));

        addCastingOption(new MadnessCast("{X}{R}"));
    }
}
