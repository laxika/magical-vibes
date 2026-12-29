package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsPermanentPredicate;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "EOE", collectorNumber = "202")
public class PullThroughTheWeft extends Card {

    public PullThroughTheWeft() {
        CardPredicate nonlandPermanent = new CardAllOfPredicate(List.of(
                new CardIsPermanentPredicate(),
                new CardNotPredicate(new CardTypePredicate(CardType.LAND))));
        CardPredicate land = new CardTypePredicate(CardType.LAND);

        addSpellEffect(new PutCardsIntoHandEffect(
                Subjects.targetGraveyardCards(nonlandPermanent, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2)));
        addSpellEffect(new PutCardsOntoBattlefieldEffect(
                Subjects.targetGraveyardCards(land, GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2)).enteringTapped());
    }
}
