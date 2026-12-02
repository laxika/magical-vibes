package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MMQ", collectorNumber = "134")
public class EnslavedHorror extends Card {

    public EnslavedHorror() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChooseCardEffect.upTo(Subjects.cardsInGraveyards(
                                        Subjects.except(Subjects.eachPlayer(), Subjects.you()),
                                        new CardTypePredicate(CardType.CREATURE)), 1,
                                "a creature card to return to the battlefield")
                        .eachChooses(Subjects.except(Subjects.eachPlayer(), Subjects.you())),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }
}
