package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.TeamworkCostPaid;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.TeamworkCost;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;

import java.util.List;

@CardRegistration(set = "MSH", collectorNumber = "118")
public class TooEvilToStayDead extends Card {

    public TooEvilToStayDead() {
        PutCardsOntoBattlefieldEffect regularReturn = PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(
                new CardAllOfPredicate(List.of(
                        new CardTypePredicate(CardType.CREATURE),
                        new CardMaxManaValuePredicate(4))));
        PutCardsOntoBattlefieldEffect teamworkReturn = PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(
                new CardTypePredicate(CardType.CREATURE));

        addCastingCost(new TeamworkCost(4));
        addSpellEffect(new ConditionalReplacementEffect(
                new TeamworkCostPaid(), regularReturn, teamworkReturn));
    }
}
