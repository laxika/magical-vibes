package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ReduceOwnCastCostEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtLeastPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "TDM", collectorNumber = "19")
public class RallyTheMonastery extends Card {

    public RallyTheMonastery() {
        addStaticEffect(new ConditionalEffect(
                Conditions.castAnotherSpellThisTurn(),
                new ReduceOwnCastCostEffect(new Fixed(2))));

        CreateTokenEffect monkToken = CreateTokenEffect.creature("Monk", 1, 1, CardColor.WHITE, CardSubtype.MONK)
                .withAmount(2).withKeywords(Keyword.PROWESS);

        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Create two 1/1 white Monk creature tokens with prowess",
                        monkToken),
                new ChooseOneEffect.ChooseOneOption(
                        "Up to two target creatures you control each get +2/+2 until end of turn",
                        List.<CardEffect>of(BoostEffect.target(2, 2)),
                        TargetFilters.creatureYouControl(), null, 0, 2, false, null),
                new ChooseOneEffect.ChooseOneOption(
                        "Destroy target creature with power 4 or greater",
                        DestroyTargetPermanentEffect.forTargetGroup(0),
                        new PermanentPredicateTargetFilter(
                                new PermanentAllOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentPowerAtLeastPredicate(4))),
                                "Target must be a creature with power 4 or greater"))
        )));
    }
}
