package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.DynamicAmount;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.condition.AllOf;
import com.github.laxika.magicalvibes.model.condition.AmountAtLeast;
import com.github.laxika.magicalvibes.model.effect.ChooseCardNameAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseNumberAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardHasNameChosenThisResolutionPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;

@CardRegistration(set = "CHK", collectorNumber = "180")
public class Mindblaze extends Card {

    public Mindblaze() {
        DynamicAmount named = AmountThisWay.revealedCards(new CardHasNameChosenThisResolutionPredicate());
        var targetPlayer = target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.ANY),
                "Target must be a player"
        ));
        addSpellEffect(ChooseCardNameAtResolutionEffect.excluding(CardType.LAND));
        addSpellEffect(new ChooseNumberAtResolutionEffect(1, Integer.MAX_VALUE));
        targetPlayer.addSpellEffect(RevealTopCardOfLibraryEffect.wholeLibrary(Subjects.targetPlayer()));
        targetPlayer.addSpellEffect(new ConditionalEffect(
                new AllOf(List.of(AmountAtLeast.atLeast(named, new XValue()), AmountAtLeast.atLeast(new XValue(), named))),
                DealDamageEffect.to(Subjects.targetPlayer(), 8)));
        targetPlayer.addSpellEffect(new ShuffleLibraryEffect(Subjects.targetPlayer()));
    }
}
