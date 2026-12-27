package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "M20", collectorNumber = "210")
public class KaaliaZenithSeeker extends Card {

    public KaaliaZenithSeeker() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(6, Subjects.you()),
                ChooseCardEffect.upToOneOfEach(Subjects.cardsThisWay(StepKind.LOOK),
                        new ChooseCardEffect.Each(new CardSubtypePredicate(CardSubtype.ANGEL), "an Angel card"),
                        new ChooseCardEffect.Each(new CardSubtypePredicate(CardSubtype.DEMON), "a Demon card"),
                        new ChooseCardEffect.Each(new CardSubtypePredicate(CardSubtype.DRAGON), "a Dragon card"))
                        .offeringEachOnce()
                        .pickingInSearchWindow("You may reveal a angel card from among them and put it into your hand.",
                                "You may reveal a demon card from among them and put it into your hand.",
                                "You may reveal a dragon card from among them and put it into your hand."),
                new RevealCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.theRest(StepKind.LOOK)));
    }
}
