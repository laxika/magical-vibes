package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.EachPlayerSearchesLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "XLN", collectorNumber = "34")
@CardRegistration(set = "HOB", collectorNumber = "26")
@CardRegistration(set = "SLD", collectorNumber = "2372")
public class SettleTheWreckage extends Card {

    public SettleTheWreckage() {
        addSpellEffect(new ExileTargetPermanentEffect(Subjects.controlledBy(Subjects.targetPlayerDeclaredElsewhere(),
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(), new PermanentIsAttackingPredicate())))));
        addSpellEffect(EachPlayerSearchesLibraryEffect.maySearch(Subjects.targetPlayer(),
                CardPredicateUtils.basicLand(), new AmountThisWay(StepKind.EXILE),
                LibrarySearchDestination.BATTLEFIELD_TAPPED));
    }
}
