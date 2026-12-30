package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "EMN", collectorNumber = "171")
@CardRegistration(set = "VOW", collectorNumber = "221")
@CardRegistration(set = "SIR", collectorNumber = "216")
@CardRegistration(set = "DBL", collectorNumber = "488")
@CardRegistration(set = "EOC", collectorNumber = "108")
public class SplendidReclamation extends Card {

    public SplendidReclamation() {
        addSpellEffect(PutCardsOntoBattlefieldEffect.allFromYourGraveyard(new CardTypePredicate(CardType.LAND))
                .enteringTapped());
    }
}
