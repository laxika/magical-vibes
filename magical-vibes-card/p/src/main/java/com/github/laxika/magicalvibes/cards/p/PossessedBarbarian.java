package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantColorEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "TOR", collectorNumber = "111")
public class PossessedBarbarian extends Card {

    public PossessedBarbarian() {
        Condition threshold = Conditions.cardsInGraveyardAtLeast(7);
        addStaticEffect(new ConditionalEffect(threshold,
                new StaticBoostEffect(1, 1, Subjects.source())));
        addStaticEffect(new ConditionalEffect(threshold,
                new GrantColorEffect(CardColor.BLACK, Subjects.source(), true)));
        addStaticEffect(new ConditionalEffect(threshold,
                new GrantActivatedAbilityEffect(
                        new ActivatedAbility(
                                true,
                                "{2}{B}",
                                List.of(new DestroyTargetPermanentEffect()),
                                "{2}{B}, {T}: Destroy target red creature.",
                                new PermanentPredicateTargetFilter(
                                        new PermanentAllOfPredicate(List.of(
                                                new PermanentIsCreaturePredicate(),
                                                new PermanentColorInPredicate(Set.of(CardColor.RED))
                                        )),
                                        "Target must be a red creature."
                                )
                        ),
                        Subjects.source())));
    }
}
