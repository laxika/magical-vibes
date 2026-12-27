package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "NPH", collectorNumber = "44")
public class PsychicSurgery extends Card {

    public PsychicSurgery() {
        addTrigger(Triggers.opponentShufflesLibrary(),
                new MayEffect(SequenceEffect.of(
                        LookAtTopCardsOfTargetLibraryEffect.lookingAt(2, Subjects.triggeringPlayer()),
                        ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.LOOK), 1, "one of those cards")
                                .pickingInSearchWindow("You may exile one of these cards. "
                                        + "The rest will be put on top of the library."),
                        ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)),
                        PutCardsIntoLibraryEffect.onTop(Subjects.theRest(StepKind.LOOK)).arrangedBy(Subjects.you())),
                        "look at the top two cards of that library"));
    }
}
