package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSupertype;
import com.github.laxika.magicalvibes.model.SpellCastTimingRestriction;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.AmountComparison;
import com.github.laxika.magicalvibes.model.effect.AnyOfCost;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentAtEndOfCombatEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.PayManaCost;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSupertypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "ICE", collectorNumber = "107")
public class WintersChill extends Card {

    public WintersChill() {
        // Cast this spell only during combat before blockers are declared.
        setSpellCastTimingRestriction(SpellCastTimingRestriction.COMBAT_BEFORE_BLOCKERS);

        // X can't be greater than the number of snow lands you control.
        setXValueCap(new PermanentCount(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsLandPredicate(),
                        new PermanentHasSupertypePredicate(CardSupertype.SNOW)
                )),
                CountScope.CONTROLLER));

        // For each of X target attacking creatures, its controller may pay {1} or {2}. If they don't, it is
        // destroyed at end of combat; if they pay only {1}, all combat damage to and by it this combat is prevented.
        targetExactlyX(new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentIsAttackingPredicate()
                )),
                "Targets must be attacking creatures"
        ), 100)
                .addSpellEffect(RepeatEffect.forEachTarget(new UnlessPaysEffect(
                        Subjects.controllerOf(Subjects.target()),
                        AnyOfCost.of(new PayManaCost("{2}"), new PayManaCost("{1}")),
                        new DestroyTargetPermanentAtEndOfCombatEffect(),
                        new ConditionalEffect(AmountComparison.atMost(new AmountThisWay(StepKind.PAY_MANA), 1),
                                SequenceEffect.of(
                                        PreventDamageEffect.allCombatToTargetCreatures()
                                                .lasting(Duration.UNTIL_END_OF_COMBAT),
                                        PreventDamageEffect.allCombatByTargetCreatures()
                                                .lasting(Duration.UNTIL_END_OF_COMBAT))))));
    }
}
