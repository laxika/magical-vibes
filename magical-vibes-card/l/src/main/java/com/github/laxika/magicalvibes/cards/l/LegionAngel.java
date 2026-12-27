package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ZNR", collectorNumber = "23")
public class LegionAngel extends Card {

    public LegionAngel() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChooseCardEffect.upTo(Subjects.cardsOutsideTheGame(Subjects.you(), new CardNamedPredicate("Legion Angel")), 1,
                        "a card named Legion Angel you own from outside the game").revealing(),
                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }
}
