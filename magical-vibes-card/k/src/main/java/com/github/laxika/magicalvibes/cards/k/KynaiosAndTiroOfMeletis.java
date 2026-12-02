package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "C16", collectorNumber = "36")
public class KynaiosAndTiroOfMeletis extends Card {

    public KynaiosAndTiroOfMeletis() {
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                SequenceEffect.of(
                        new DrawCardEffect(1),
                        ChooseCardEffect.upTo(Subjects.cardsInHands(Subjects.eachPlayer(),
                                new CardTypePredicate(CardType.LAND)), 1, "a land card to put onto the battlefield")
                                .eachChooses(Subjects.eachPlayer()),
                        new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE), false, null, null),
                        new DrawCardEffect(1, Subjects.except(Subjects.eachOpponent(),
                                Subjects.playersThisWay(StepKind.RETURN)))));
    }
}
