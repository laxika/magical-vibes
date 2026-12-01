package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ReturnPermanentToHandCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;

import java.util.List;

@CardRegistration(set = "CHK", collectorNumber = "91")
public class SoratamiSeer extends Card {

    public SoratamiSeer() {
        // {4}, Return two lands you control to their owner's hand: Discard all the cards in your
        // hand, then draw that many cards.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{4}",
                List.of(ReturnPermanentToHandCost.youControl(2, new PermanentIsLandPredicate(), "lands you control"),
                        SequenceEffect.of(new DiscardHandEffect(), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD)))),
                "{4}, Return two lands you control to their owner's hand: Discard all the cards in your hand, then draw that many cards."
        ));
    }
}
