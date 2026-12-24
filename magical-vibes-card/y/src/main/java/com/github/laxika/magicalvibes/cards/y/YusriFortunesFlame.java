package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.condition.SpellXAtLeast;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.FlipUntilLoseEffect;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.AlternativeCostForSpellsEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseNumberAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MH2", collectorNumber = "218")
public class YusriFortunesFlame extends Card {

    public YusriFortunesFlame() {
        addTrigger(Triggers.attacks(), new ChooseNumberAtResolutionEffect(1, 5),
                FlipUntilLoseEffect.flip(new XValue(), new ConditionalEffect(new SpellXAtLeast(5),
                        GrantStaticEffectToPlayerEffect.untilEndOfTurn(new AlternativeCostForSpellsEffect("{0}", null, null,
                                false, true)))),
                new DrawCardEffect(new AmountThisWay(StepKind.FLIP)),
                // 2 for each flip lost: the flips less the flips won.
                DealDamageEffect.to(Subjects.you(), new Sum(new Scaled(new XValue(), 2),
                        new Scaled(new AmountThisWay(StepKind.FLIP), -2))));
    }
}
