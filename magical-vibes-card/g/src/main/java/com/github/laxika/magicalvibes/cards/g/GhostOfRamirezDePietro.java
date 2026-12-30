package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedByCreaturesMatchingPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate.Way;
import com.github.laxika.magicalvibes.model.filter.CardPutIntoGraveyardPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentToughnessAtLeastPredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "CMM", collectorNumber = "97")
@CardRegistration(set = "LCC", collectorNumber = "157")
public class GhostOfRamirezDePietro extends Card {

    public GhostOfRamirezDePietro() {
        addStaticEffect(new CantBeBlockedByCreaturesMatchingPredicateEffect(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentToughnessAtLeastPredicate(3)))));

        addTrigger(Triggers.dealsCombatDamageToPlayer(), new PutCardsIntoHandEffect(Subjects.upToOneTargetCard(
                new CardAnyOfPredicate(List.of(
                        CardPutIntoGraveyardPredicate.thisTurn(Way.DISCARDED),
                        CardPutIntoGraveyardPredicate.thisTurn(Way.FROM_LIBRARY))),
                GraveyardSearchScope.ALL_GRAVEYARDS)));
    }
}
