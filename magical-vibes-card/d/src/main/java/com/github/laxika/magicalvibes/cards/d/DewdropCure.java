package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.condition.GiftPromised;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.GiftEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "BLB", collectorNumber = "10")
public class DewdropCure extends Card {

    public DewdropCure() {
        CardAllOfPredicate creatureCards = new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.CREATURE),
                new CardMaxManaValuePredicate(2)
        ));

        addStaticEffect(new GiftEffect(2));
        addSpellEffect(new ConditionalEffect(new GiftPromised(),
                        new DrawCardEffect(1, Subjects.giftOpponent())));
        addSpellEffect(new ConditionalEffect(new GiftPromised(),
                        new PutCardsOntoBattlefieldEffect(
                                Subjects.targetGraveyardCards(creatureCards,
                                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 3))));
        addSpellEffect(new ConditionalEffect(new NotCondition(new GiftPromised()),
                        new PutCardsOntoBattlefieldEffect(
                                Subjects.targetGraveyardCards(creatureCards,
                                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD, 2))));
    }
}
