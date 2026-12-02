package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.PlayersInGame;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RevealCardsFromTopUntilEffect;

@CardRegistration(set = "MAT", collectorNumber = "23")
@CardRegistration(set = "MAT", collectorNumber = "73")
@CardRegistration(set = "MAT", collectorNumber = "123")
@CardRegistration(set = "MAT", collectorNumber = "163")
@CardRegistration(set = "SOC", collectorNumber = "280")
public class OpenTheWay extends Card {

    public OpenTheWay() {
        setXValueCap(new PlayersInGame());
        CardTypePredicate landCard = new CardTypePredicate(CardType.LAND);
        addSpellEffect(new RevealCardsFromTopUntilEffect(Subjects.you(), landCard, new XValue()));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(Subjects.revealedThisWay(landCard)).enteringTapped());
        addSpellEffect(PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.restRevealedThisWay(landCard)));
    }
}
