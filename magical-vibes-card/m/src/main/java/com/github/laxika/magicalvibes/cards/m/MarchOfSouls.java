package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;

@CardRegistration(set = "PLS", collectorNumber = "10")
public class MarchOfSouls extends Card {

    public MarchOfSouls() {
        addSpellEffect(DestroyTargetPermanentEffect.all(new PermanentIsCreaturePredicate(), true));
        addSpellEffect(CreateTokenEffect.whiteSpirit(1)
                .withAmount(new AmountThisWay(StepKind.DESTROY).controlledByYou())
                        .forController(Subjects.eachPlayer()));
    }
}
