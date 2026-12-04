package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.HandChoiceDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardsFromTargetHandEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.filter.PlayerPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.PlayerRelation;
import com.github.laxika.magicalvibes.model.filter.PlayerRelationPredicate;

import java.util.List;

@CardRegistration(set = "EVE", collectorNumber = "47")
public class TalarasBane extends Card {

    public TalarasBane() {
        // Target opponent reveals their hand. You choose a green or white creature card from it. You gain life equal to
        // that creature card's toughness (read while it is still in their hand), then that player discards that card.
        target(new PlayerPredicateTargetFilter(
                new PlayerRelationPredicate(PlayerRelation.OPPONENT),
                "Target must be an opponent"
        )).addSpellEffect(new ChooseCardsFromTargetHandEffect(new Fixed(1), List.of(), List.of(CardType.CREATURE),
                        HandChoiceDestination.KEEP_IN_HAND, false, new CardAnyOfPredicate(List.of(
                        new CardColorPredicate(CardColor.GREEN), new CardColorPredicate(CardColor.WHITE)))))
                .addSpellEffect(new GainLifeEffect(AmountThisWay.chosenToughness()))
                .addSpellEffect(new DiscardCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }
}
