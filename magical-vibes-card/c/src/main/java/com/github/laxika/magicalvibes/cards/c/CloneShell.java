package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutImprintedCreatureOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SOM", collectorNumber = "143")
@CardRegistration(set = "2XM", collectorNumber = "241")
public class CloneShell extends Card {

    public CloneShell() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(4, Subjects.you()),
                ChooseCardEffect.oneOf(Subjects.cardsThisWay(StepKind.LOOK), "one of those cards")
                        .pickingInSearchWindow("Exile one card face down (imprint). The rest go to the bottom of your "
                                + "library in any order."),
                ExileCardsEffect.cardsWithSource(Subjects.cardsThisWay(StepKind.CHOOSE))
                        .exiledFaceDown(ExileCardsEffect.FaceDown.YOU_MAY_LOOK)
                        .imprintingOnSource(),
                PutCardsIntoLibraryEffect.onBottom(Subjects.theRest(StepKind.LOOK))));
        addTrigger(Triggers.dies(ObjectRelation.THIS), new PutImprintedCreatureOntoBattlefieldEffect());
    }
}
