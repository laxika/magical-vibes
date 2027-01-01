package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsSourcePermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "PIP", collectorNumber = "1")
@CardRegistration(set = "PIP", collectorNumber = "339")
@CardRegistration(set = "PIP", collectorNumber = "529")
@CardRegistration(set = "PIP", collectorNumber = "867")
@CardRegistration(set = "PIP", collectorNumber = "1064")
public class CaesarLegionsEmperor extends Card {

    public CaesarLegionsEmperor() {
        PermanentAllOfPredicate anotherCreature = new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(),
                new PermanentNotPredicate(new PermanentIsSourcePermanentPredicate())
        ));
        PermanentCount creatureTokens = new PermanentCount(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentIsTokenPredicate()
                )),
                CountScope.CONTROLLER);

        ChooseOneEffect chooseTwo = new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Create two 1/1 red and white Soldier creature tokens with haste that are tapped and attacking",
                        CreateTokenEffect.creature("Soldier", 1, 1, List.of(CardColor.RED, CardColor.WHITE),
                                CardSubtype.SOLDIER)
                                .withAmount(2).withKeywords(Keyword.HASTE).tappedAndAttacking()
                ),
                new ChooseOneEffect.ChooseOneOption(
                        "Draw a card and lose 1 life",
                        SequenceEffect.of(new DrawCardEffect(), new LoseLifeEffect(1))
                ),
                new ChooseOneEffect.ChooseOneOption(
                        "Caesar deals damage equal to the number of creature tokens you control to target opponent",
                        DealDamageEffect.to(Subjects.targetPlayer(), creatureTokens),
                        new PlayerPredicateTargetFilter(
                                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                                "Target must be an opponent"
                        )
                )
        ), false, 2, 2, false);

        addTrigger(Triggers.youAttack(),
                new MayEffect(
                        SequenceEffect.of(
                                new SacrificePermanentsEffect(1, anotherCreature, Subjects.you()),
                                new ConditionalEffect(HappenedThisWay.sacrificed(), new QueueReflexiveAbilityEffect(
                                        chooseTwo))),
                        "Sacrifice another creature?"
                ));
    }
}
