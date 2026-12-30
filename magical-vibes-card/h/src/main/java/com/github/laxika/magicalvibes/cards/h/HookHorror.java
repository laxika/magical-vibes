package com.github.laxika.magicalvibes.cards.h;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBoostCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardIsAmongCardsPredicate;
import com.github.laxika.magicalvibes.model.filter.CardToughnessAtLeastPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "HBG", collectorNumber = "44")
public class HookHorror extends Card {

    public HookHorror() {
        addTrigger(Triggers.dies(ObjectRelation.THIS), SequenceEffect.of(
                PerpetuallyBoostCardEffect.toThisCard(-1, -1),
                new PutCardsOntoBattlefieldEffect(Subjects.cardsInGraveyards(Subjects.eachPlayer(),
                        new CardAllOfPredicate(List.of(
                                new CardIsAmongCardsPredicate(Subjects.sourceObjectCard()),
                                new CardToughnessAtLeastPredicate(1)))))));
    }
}
