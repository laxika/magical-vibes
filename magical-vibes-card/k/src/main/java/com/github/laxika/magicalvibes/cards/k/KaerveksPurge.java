package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

/**
 * Kaervek's Purge — {X}{B}{R} Sorcery.
 * Destroy target creature with mana value X. If that creature dies this way, Kaervek's Purge deals
 * damage equal to the creature's power to the creature's controller.
 */
@CardRegistration(set = "MIR", collectorNumber = "270")
public class KaerveksPurge extends Card {

    public KaerveksPurge() {
        target(new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentManaValueEqualsXPredicate())),
                "Target must be a creature with mana value X."
        )).addSpellEffect(new DestroyTargetPermanentEffect());
        addSpellEffect(new ConditionalEffect(HappenedThisWay.died(StepKind.DESTROY),
                DealDamageEffect.to(Subjects.controllerOf(Subjects.target()),
                        new AmountThisWay(StepKind.DESTROY, AmountThisWay.Stat.POWER))));
    }
}
