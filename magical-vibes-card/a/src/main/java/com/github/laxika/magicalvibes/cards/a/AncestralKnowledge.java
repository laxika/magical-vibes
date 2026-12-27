package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.CumulativeUpkeepEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "WTH", collectorNumber = "32")
public class AncestralKnowledge extends Card {

    public AncestralKnowledge() {
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), new CumulativeUpkeepEffect("{1}"));

        addTrigger(Triggers.enters(ObjectRelation.THIS),
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(10, Subjects.you()),
                ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.LOOK), 10, "any number of those cards")
                        .pickingInSearchWindow("You may exile any number of these cards, one at a time. "
                                + "The rest will be put on top of the library."),
                ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)),
                PutCardsIntoLibraryEffect.onTop(Subjects.theRest(StepKind.LOOK)).arrangedBy(Subjects.you()));

        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS), new ShuffleLibraryEffect(false));
    }
}
