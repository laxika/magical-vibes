package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

@CardRegistration(set = "ECC", collectorNumber = "7")
@CardRegistration(set = "ECC", collectorNumber = "27")
public class AberrantReturn extends Card {

    public AberrantReturn() {
        CardTypePredicate creatureCards = new CardTypePredicate(CardType.CREATURE);

        addSpellEffect(new PutCardsOntoBattlefieldEffect(
                Subjects.targetGraveyardCards(creatureCards,
                        GraveyardSearchScope.ALL_GRAVEYARDS, 3).atLeast(new Fixed(1)))
                .underControlOf(Subjects.you()).withCounters(CounterType.MINUS_ONE_MINUS_ONE, 1));
    }
}
