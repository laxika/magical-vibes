package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "M14", collectorNumber = "111")
@CardRegistration(set = "FDN", collectorNumber = "183")
@CardRegistration(set = "FDN", collectorNumber = "323")
@CardRegistration(set = "FDN", collectorNumber = "387")
@CardRegistration(set = "SLD", collectorNumber = "233")
@CardRegistration(set = "MKC", collectorNumber = "138")
@CardRegistration(set = "FIC", collectorNumber = "283")
public class RiseOfTheDarkRealms extends Card {

    public RiseOfTheDarkRealms() {
        // Put all creature cards from all graveyards onto the battlefield under your control.
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.cardsInGraveyards(
                Subjects.eachPlayer(),
                new CardTypePredicate(CardType.CREATURE)))
                .underControlOf(Subjects.you()));
    }
}
