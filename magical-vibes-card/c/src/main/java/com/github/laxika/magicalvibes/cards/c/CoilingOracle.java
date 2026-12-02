package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DIS", collectorNumber = "107")
@CardRegistration(set = "DDO", collectorNumber = "51")
@CardRegistration(set = "MM3", collectorNumber = "157")
@CardRegistration(set = "GK2", collectorNumber = "115")
@CardRegistration(set = "2X2", collectorNumber = "194")
@CardRegistration(set = "RVR", collectorNumber = "172")
@CardRegistration(set = "C15", collectorNumber = "213")
@CardRegistration(set = "C21", collectorNumber = "212")
@CardRegistration(set = "DMC", collectorNumber = "147")
@CardRegistration(set = "BLC", collectorNumber = "250")
@CardRegistration(set = "C16", collectorNumber = "188")
public class CoilingOracle extends Card {

    public CoilingOracle() {
        CardPredicate landCard = new CardTypePredicate(CardType.LAND);
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new RevealTopCardOfLibraryEffect(Subjects.you()),
                new PutCardsOntoBattlefieldEffect(Subjects.revealedThisWay(landCard))
                        .underControlOf(Subjects.you()),
                new PutCardsIntoHandEffect(Subjects.revealedThisWay(
                        new CardNotPredicate(landCard))));
    }
}
