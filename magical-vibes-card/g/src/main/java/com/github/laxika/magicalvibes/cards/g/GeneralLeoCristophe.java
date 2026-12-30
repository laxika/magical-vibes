package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersOnSourceCardEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardMaxManaValuePredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FIC", collectorNumber = "20")
@CardRegistration(set = "FIC", collectorNumber = "135")
public class GeneralLeoCristophe extends Card {

    public GeneralLeoCristophe() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                new PutCardsOntoBattlefieldEffect(Subjects.upToOneTargetCard(
                        new CardAllOfPredicate(List.of(
                                new CardTypePredicate(CardType.CREATURE),
                                new CardMaxManaValuePredicate(3))),
                        GraveyardSearchScope.CONTROLLERS_GRAVEYARD))
                        .underControlOf(Subjects.you()),
                new PutCountersOnSourceCardEffect(
                        CounterType.PLUS_ONE_PLUS_ONE,
                        new PermanentCount(new PermanentIsCreaturePredicate(), CountScope.CONTROLLER))));
    }
}
