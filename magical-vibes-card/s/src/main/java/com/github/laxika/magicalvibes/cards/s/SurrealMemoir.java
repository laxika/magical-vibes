package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "ROE", collectorNumber = "167")
@CardRegistration(set = "IMA", collectorNumber = "148")
@CardRegistration(set = "2X2", collectorNumber = "127")
@CardRegistration(set = "C20", collectorNumber = "161")
public class SurrealMemoir extends Card {

    public SurrealMemoir() {
        addSpellEffect(PutCardsIntoHandEffect.chosenFromYourGraveyard(ChooseCardEffect.atRandom(
                Subjects.cardsInYourGraveyard(new CardTypePredicate(CardType.INSTANT)),
                "instant cards in your graveyard")));
    }
}
