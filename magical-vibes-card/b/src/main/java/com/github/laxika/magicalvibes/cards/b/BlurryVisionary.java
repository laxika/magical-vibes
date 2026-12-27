package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsBackToBackEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MB2", collectorNumber = "290")
@CardRegistration(set = "MB2", collectorNumber = "526")
public class BlurryVisionary extends Card {

    public BlurryVisionary() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(2, Subjects.you()),
                ChooseCardEffect.oneOf(Subjects.cardsThisWay(StepKind.LOOK), "one of those cards")
                        .pickingInSearchWindow("Choose which card to put in front of the modal double-faced card."),
                new PutCardsBackToBackEffect(Subjects.cardsThisWay(StepKind.CHOOSE), Subjects.theRest(StepKind.LOOK)));
    }
}
