package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.RepeatedAdditionalCostCount;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PhaseOutEffect;
import com.github.laxika.magicalvibes.model.effect.RepeatableAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;

import java.util.List;

@CardRegistration(set = "DMU", collectorNumber = "147")
public class TemporalFirestorm extends Card {

    public TemporalFirestorm() {
        addCastingCost(new RepeatableAdditionalManaCost(
                List.of("{1}{W}", "{1}{U}"), true, 1));
        addSpellEffect(ChoosePermanentsEffect.upTo(
                new Sum(new RepeatedAdditionalCostCount("{1}{W}"),
                        new RepeatedAdditionalCostCount("{1}{U}")),
                Subjects.controlledBy(Subjects.you(), new PermanentAnyOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentIsPlaneswalkerPredicate()))),
                "creatures and/or planeswalkers you control to phase out"));
        addSpellEffect(new PhaseOutEffect(Subjects.thisWay(StepKind.CHOOSE)));
        addSpellEffect(DealDamageEffect.toEachCreatureAndPlaneswalker(5));
    }
}
