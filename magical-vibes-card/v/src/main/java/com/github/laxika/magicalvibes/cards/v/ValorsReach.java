package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControllerMainPhase;
import com.github.laxika.magicalvibes.model.effect.AdditionalCombatPhaseEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MOC", collectorNumber = "69")
public class ValorsReach extends Card {

    public ValorsReach() {
        addTrigger(Triggers.youAttack(),
                TriggerOptions.DEFAULT.withEventCondition(Conditions.attackersExactly(2)),
                new GrantKeywordEffect(Keyword.DOUBLE_STRIKE, Subjects.triggeringAttackers()));
        // One ability: "untap up to two target creatures your team controls. If it's a main phase, there is an
        // additional combat phase after this phase, followed by an additional main phase."
        CardEffect untap = new UntapPermanentsEffect(Subjects.allTargets());
        addTrigger(Triggers.chaosEnsues(),
                untap,
                new ConditionalEffect(
                        new ControllerMainPhase(),
                        AdditionalCombatPhaseEffect.followedByMainPhase(1)));
        target(TargetFilters.creatureYouControl(), 0, 2).bindEffect(untap);
    }
}
