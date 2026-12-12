package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "FRA", collectorNumber = "59")
public class OverwriteTheMultiverse extends Card {

    public OverwriteTheMultiverse() {
        // Exile all creatures.
        addSpellEffect(ExileTargetPermanentEffect.all(new PermanentIsCreaturePredicate()));
        // Empower Jace X, where X is the number of creatures exiled this way.
        addSpellEffect(new EmpowerJaceEffect(new AmountThisWay(StepKind.EXILE)));
    }
}
