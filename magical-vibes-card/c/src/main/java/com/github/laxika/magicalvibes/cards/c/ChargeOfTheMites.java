package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ToxicEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.filter.PermanentAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "ONE", collectorNumber = "6")
public class ChargeOfTheMites extends Card {

    public ChargeOfTheMites() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Charge of the Mites deals damage equal to the number of creatures you control to target creature or planeswalker",
                        DealDamageEffect.toTargetCreatureOrPlaneswalker(new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER)),
                        new PermanentPredicateTargetFilter(
                                new PermanentAnyOfPredicate(List.of(
                                        new PermanentIsCreaturePredicate(),
                                        new PermanentIsPlaneswalkerPredicate())),
                                "Target must be a creature or planeswalker."
                        )),
                new ChooseOneEffect.ChooseOneOption(
                        "Create two 1/1 colorless Phyrexian Mite artifact creature tokens with toxic 1 and this token can't block",
                        CreateTokenEffect.colorlessCreature("Mite", 1, 1, CardSubtype.PHYREXIAN, CardSubtype.MITE)
                                .withAmount(2).withTypes(CardType.ARTIFACT).withKeywords(Keyword.TOXIC)
                                .withAbilities(List.of(StaticAbility.of(SequenceEffect.of(new CantBlockEffect(), new ToxicEffect(1))))))
        )));
    }
}
