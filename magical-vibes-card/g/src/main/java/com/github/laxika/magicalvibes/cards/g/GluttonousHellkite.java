package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.GrantAdditionalCounterToTriggeringCreatureSpellEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "M3C", collectorNumber = "73")
@CardRegistration(set = "M3C", collectorNumber = "125")
public class GluttonousHellkite extends Card {

    public GluttonousHellkite() {
        addTrigger(Triggers.youCastThisSpell(),
                new SacrificePermanentsEffect(
                new XValue(), new PermanentIsCreaturePredicate(), Subjects.eachPlayer()),
                new GrantAdditionalCounterToTriggeringCreatureSpellEffect(CounterType.PLUS_ONE_PLUS_ONE,
                        new Scaled(new AmountThisWay(StepKind.SACRIFICE), 2)));
    }
}
