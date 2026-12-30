package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "LGN", collectorNumber = "76")
public class InfernalCaretaker extends Card {

    public InfernalCaretaker() {
        addMorph("{3}{B}");
        addTrigger(Triggers.turnedFaceUp(null, ObjectRelation.THIS),
                new PutCardsIntoHandEffect(Subjects.cardsInGraveyards(
                        Subjects.eachPlayer(),
                        new CardSubtypePredicate(CardSubtype.ZOMBIE))));
    }
}
