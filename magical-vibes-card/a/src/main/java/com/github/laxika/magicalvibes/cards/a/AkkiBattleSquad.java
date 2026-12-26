package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.AdditionalCombatPhaseEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsModifiedPredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "NEC", collectorNumber = "18")
@CardRegistration(set = "NEC", collectorNumber = "57")
public class AkkiBattleSquad extends Card {

    public AkkiBattleSquad() {
        var modifiedCreature = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentIsModifiedPredicate()));
        addTrigger(Triggers.youAttack(),
                TriggerOptions.DEFAULT.withEventCondition(
                        Conditions.attackedWith(modifiedCreature)).withLimit(TriggerLimit.ONCE_EACH_TURN),
                SequenceEffect.of(
                        new UntapPermanentsEffect(Subjects.controlledBy(Subjects.you(), modifiedCreature)),
                        new AdditionalCombatPhaseEffect(1)));
    }
}
