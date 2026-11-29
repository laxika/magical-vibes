package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.DiscardAnyNumberEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "BRO", collectorNumber = "141")
public class MishrasCommand extends Card {

    public MishrasCommand() {
        setAllowSharedTargets(true);
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Choose target player. They may discard up to X cards, then draw a card for each card discarded this way",
                        List.of(DiscardAnyNumberEffect.upTo(new XValue(), Subjects.targetPlayer()),
                                new DrawCardEffect(new AmountThisWay(StepKind.DISCARD),
                                        Subjects.targetPlayerDeclaredElsewhere())),
                        new PlayerPredicateTargetFilter(
                                new PlayerRelationPredicate(PlayerRelation.ANY),
                                "Target must be a player.")),
                new ChooseOneEffect.ChooseOneOption(
                        "Mishra's Command deals X damage to target creature",
                        DealDamageEffect.toTargetCreature(new XValue()),
                        TargetFilters.creature()),
                new ChooseOneEffect.ChooseOneOption(
                        "Mishra's Command deals X damage to target planeswalker",
                        DealDamageEffect.toTargetCreatureOrPlaneswalker(new XValue()),
                        new PermanentPredicateTargetFilter(
                                new PermanentIsPlaneswalkerPredicate(),
                                "Target must be a planeswalker.")),
                new ChooseOneEffect.ChooseOneOption(
                        "Target creature gets +X/+0 and gains haste until end of turn",
                        List.of(
                                BoostEffect.target(new XValue(), new Fixed(0)),
                                new GrantKeywordEffect(Keyword.HASTE, Subjects.target())),
                        TargetFilters.creature())
        ), 2));
    }
}
