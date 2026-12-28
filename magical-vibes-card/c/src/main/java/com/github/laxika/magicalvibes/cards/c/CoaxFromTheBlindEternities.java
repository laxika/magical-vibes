package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

@CardRegistration(set = "EMN", collectorNumber = "51")
public class CoaxFromTheBlindEternities extends Card {

    public CoaxFromTheBlindEternities() {
        CardSubtypePredicate eldrazi = new CardSubtypePredicate(CardSubtype.ELDRAZI);
        addSpellEffect(ChooseCardEffect.upTo(Subjects.allOf(
                        Subjects.cardsOutsideTheGame(Subjects.you(), eldrazi),
                        Subjects.faceUpExiledCards(Subjects.you(), eldrazi)), 1,
                "an Eldrazi card you own from outside the game or in exile").revealing());
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
    }
}
