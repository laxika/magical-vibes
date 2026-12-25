package com.github.laxika.magicalvibes.cards.y;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.GrantAdditionalBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByDefendingPlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "MIR", collectorNumber = "48")
public class Yare extends Card {

    private static final int POWER_BOOST = 3;
    private static final int TOUGHNESS_BOOST = 0;
    private static final int ADDITIONAL_BLOCKS = 2;

    public Yare() {
        target(new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentControlledByDefendingPlayerPredicate())),
                "Target must be a creature defending player controls"))
                .addSpellEffect(BoostEffect.target(POWER_BOOST, TOUGHNESS_BOOST))
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(
                        new GrantAdditionalBlockEffect(ADDITIONAL_BLOCKS), Subjects.target()));
    }
}
