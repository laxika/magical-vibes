package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.LookAtTopCardsOfTargetLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "FIN", collectorNumber = "215")
@CardRegistration(set = "FIN", collectorNumber = "479")
@CardRegistration(set = "FIN", collectorNumber = "569")
public class ChocoSeekerOfParadise extends Card {

    public ChocoSeekerOfParadise() {
        addTrigger(Triggers.youAttack().withFilter(new PermanentHasSubtypePredicate(CardSubtype.BIRD)),
                LookAtTopCardsOfTargetLibraryEffect.lookingAt(new EventValue(), Subjects.you()),
                ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.LOOK), 1, "one of them")
                        .pickingInWholeList("You may put one of them into your hand.",
                                "You may put one of them into your hand."),
                new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                ChooseCardEffect.upTo(Subjects.cardsThisWay(StepKind.LOOK, new CardTypePredicate(CardType.LAND)),
                                Integer.MAX_VALUE, "land cards")
                        .pickingInWholeList("Put any number of land cards from among them onto the battlefield tapped.",
                                "Put any number of land cards from among them onto the battlefield tapped."),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsThisWay(StepKind.CHOOSE)).enteringTapped(),
                new PutCardsIntoGraveyardEffect(Subjects.theRest(StepKind.LOOK)));
        addTrigger(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL), BoostEffect.self(1, 0));
    }
}
