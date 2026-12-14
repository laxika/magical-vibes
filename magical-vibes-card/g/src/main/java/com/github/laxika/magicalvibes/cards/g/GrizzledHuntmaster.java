package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.ExileCardFromHandEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsWithSameNameEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "YMID", collectorNumber = "49")
public class GrizzledHuntmaster extends Card {

    public GrizzledHuntmaster() {
        CardTypePredicate creature = new CardTypePredicate(CardType.CREATURE);
        // "For each card exiled from your hand this way": the first card and those the search exiled from the hand.
        // With no card exiled first there is nothing to conjure, so the choice from outside the game is skipped too.
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                ExileCardFromHandEffect.upToOne(creature),
                new ConditionalEffect(HappenedThisWay.exiled(), SequenceEffect.of(
                        ExileCardsWithSameNameEffect.anyNumber(Subjects.cardsThisWay(StepKind.EXILE))
                                .searching(Subjects.you(), Zone.HAND, Zone.LIBRARY),
                        ChooseCardEffect.oneOf(Subjects.cardsOutsideTheGame(Subjects.you(), creature),
                                "a creature card you own from outside the game"),
                        ConjureCardsEffect.duplicateOf(Subjects.cardsThisWay(StepKind.CHOOSE),
                                        ConjureDestination.intoHand())
                                .times(new Sum(AmountThisWay.exiledFromHand(), new Fixed(1)))))));
    }
}
