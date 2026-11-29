package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;

import java.util.List;

@CardRegistration(set = "SOS", collectorNumber = "178")
public class BorrowedKnowledge extends Card {

    public BorrowedKnowledge() {
        addSpellEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Discard your hand, then draw cards equal to the number of cards in target opponent's hand",
                        SequenceEffect.of(new DiscardHandEffect(), new DrawCardEffect(new CardsInHand(CountScope.TARGET_PLAYER))),
                        new PlayerPredicateTargetFilter(
                                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                                "Target must be an opponent"
                        )
                ),
                new ChooseOneEffect.ChooseOneOption(
                        "Discard your hand, then draw cards equal to the number of cards discarded this way",
                        SequenceEffect.of(new DiscardHandEffect(), new DrawCardEffect(new AmountThisWay(StepKind.DISCARD)))
                )
        )));
    }
}
