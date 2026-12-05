package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MIR", collectorNumber = "59")
@CardRegistration(set = "DDI", collectorNumber = "4")
public class CoralFighters extends Card {

    public CoralFighters() {
        // Whenever this creature attacks and isn't blocked, look at the top card of defending
        // player's library. You may put that card on the bottom of that player's library.
        addTrigger(Triggers.attacksUnblocked(),
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(1, Subjects.defendingPlayer()),
                new ConditionalEffect(new HappenedThisWay(StepKind.LOOK), new MayEffect(
                        PutCardsIntoLibraryEffect.onBottom(Subjects.cardsThisWay(StepKind.LOOK)),
                        "Put that card on the bottom of that player's library?")));
    }
}
