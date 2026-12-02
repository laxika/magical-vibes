package com.github.laxika.magicalvibes.cards.z;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutExiledCardsIntoOwnersGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;

import java.util.List;

@CardRegistration(set = "ODY", collectorNumber = "285")
public class Zoologist extends Card {

    public Zoologist() {
        CardPredicate creatureCard = new CardTypePredicate(CardType.CREATURE);
        addActivatedAbility(new ActivatedAbility(
                true,
                "{3}{G}",
                List.of(new RevealTopCardOfLibraryEffect(Subjects.you()),
                        new PutCardsOntoBattlefieldEffect(Subjects.revealedThisWay(creatureCard))
                                .underControlOf(Subjects.you()),
                        new PutExiledCardsIntoOwnersGraveyardEffect(
                                Subjects.revealedThisWay(new CardNotPredicate(creatureCard)))),
                "{3}{G}, {T}: Reveal the top card of your library. If it's a creature card, put it onto "
                        + "the battlefield. Otherwise, put it into your graveyard."));
    }
}
