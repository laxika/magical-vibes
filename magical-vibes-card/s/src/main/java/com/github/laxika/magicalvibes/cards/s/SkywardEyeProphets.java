package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import java.util.List;

@CardRegistration(set = "CON", collectorNumber = "125")
@CardRegistration(set = "C13", collectorNumber = "214")
@CardRegistration(set = "CMA", collectorNumber = "193")
public class SkywardEyeProphets extends Card {

    public SkywardEyeProphets() {
        CardPredicate landCard = new CardTypePredicate(CardType.LAND);
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(new RevealTopCardOfLibraryEffect(Subjects.you()),
                        new PutCardsOntoBattlefieldEffect(Subjects.revealedThisWay(landCard))
                                .underControlOf(Subjects.you()),
                        new PutCardsIntoHandEffect(Subjects.revealedThisWay(
                                new CardNotPredicate(landCard)))),
                "{T}: Reveal the top card of your library. If it's a land card, put it onto the "
                        + "battlefield. Otherwise, put it into your hand."));
    }
}
