package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "RAV", collectorNumber = "103")
@CardRegistration(set = "DDM", collectorNumber = "52")
public class SadisticAugermage extends Card {

    public SadisticAugermage() {
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                ChooseCardEffect.exactly(Subjects.cardsInHands(Subjects.eachPlayer(), null), 1,
                        "a card to put on top of your library").eachChooses(Subjects.eachPlayer()),
                PutCardsIntoLibraryEffect.onTop(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }
}
