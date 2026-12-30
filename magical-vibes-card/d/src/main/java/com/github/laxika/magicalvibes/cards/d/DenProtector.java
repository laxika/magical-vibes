package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedByCreaturesWithLessPowerEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersOnTurnFaceUpEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DTK", collectorNumber = "181")
@CardRegistration(set = "MKC", collectorNumber = "169")
@CardRegistration(set = "C19", collectorNumber = "161")
@CardRegistration(set = "C16", collectorNumber = "147")
public class DenProtector extends Card {

    public DenProtector() {
        addStaticEffect(new CantBeBlockedByCreaturesWithLessPowerEffect());
        addMorph("{1}{G}");
        addStaticEffect(new PutCountersOnTurnFaceUpEffect(CounterType.PLUS_ONE_PLUS_ONE, 1, false));

        addTrigger(Triggers.turnedFaceUp(null, ObjectRelation.THIS),
                PutCardsIntoHandEffect.targetFromYourGraveyard(null));
    }
}
