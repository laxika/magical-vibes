package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "M15", collectorNumber = "29")
@CardRegistration(set = "MAR", collectorNumber = "48")
@CardRegistration(set = "SOA", collectorNumber = "11")
public class ReturnToTheRanks extends Card {

    public ReturnToTheRanks() {
        addSpellEffect(new PutCardsOntoBattlefieldEffect(
                Subjects.targetGraveyardCards(new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardMaxManaValuePredicate(2)
                )), GraveyardSearchScope.CONTROLLERS_GRAVEYARD, new XValue()).exactly()));
    }
}
