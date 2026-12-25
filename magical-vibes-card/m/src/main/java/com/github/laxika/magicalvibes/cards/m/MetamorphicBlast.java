package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.BecomeColorsEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.SpreeAdditionalManaCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "OTJ", collectorNumber = "57")
public class MetamorphicBlast extends Card {

    public MetamorphicBlast() {
        addCastingCost(new SpreeAdditionalManaCost(List.of("{1}", "{3}")));
        addSpellEffect(ChooseOneEffect.oneOrMore(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Until end of turn, target creature becomes a white Rabbit with base power and toughness 0/1",
                        List.of(
                                BecomeColorsEffect.of(CardColor.WHITE, Subjects.target(), Duration.UNTIL_END_OF_TURN),
                                GrantStaticEffectToPermanentsEffect.untilEndOfTurn(
                                        GrantSubtypeEffect.becomes(CardSubtype.RABBIT), Subjects.target()),
                                new SetBasePowerToughnessEffect(0, 1)),
                        TargetFilters.creature()),
                new ChooseOneEffect.ChooseOneOption(
                        "Target player draws two cards",
                        new DrawCardEffect(2, Subjects.targetPlayer()),
                        new PlayerPredicateTargetFilter(
                                new PlayerRelationPredicate(PlayerRelation.ANY),
                                "Target must be a player."))
        )));
    }
}
