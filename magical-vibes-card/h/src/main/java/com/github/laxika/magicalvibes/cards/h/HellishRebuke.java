package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.condition.TargetPlayerIs;
import com.github.laxika.magicalvibes.model.effect.GrantEffectToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "AFC", collectorNumber = "26")
public class HellishRebuke extends Card {

    public HellishRebuke() {
        addSpellEffect(GrantEffectToTargetEffect.untilEndOfTurn(
                new TriggeredAbility(Triggers.dealsDamageToPlayer(),
                        TriggerOptions.DEFAULT.withEventCondition(new TargetPlayerIs(null)),
                        SequenceEffect.of(new SacrificeSelfEffect(), new LoseLifeEffect(2))),
                Subjects.controlledBy(Subjects.eachOpponent())));
    }
}
