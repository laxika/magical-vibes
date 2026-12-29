package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.GraveyardSearchScope;
import com.github.laxika.magicalvibes.model.amount.OpponentsWithAtLeastPoisonCounters;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.CantBeBlockedByCreaturesMatchingPredicateEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;

@CardRegistration(set = "ONC", collectorNumber = "18")
@CardRegistration(set = "ONC", collectorNumber = "56")
public class GlissasRetriever extends Card {

    public GlissasRetriever() {
        addStaticEffect(new CantBeBlockedByCreaturesMatchingPredicateEffect(
                new PermanentPowerAtMostPredicate(2)));
        addTrigger(Triggers.dies(ObjectRelation.THIS), SequenceEffect.of(
                ExileCardsEffect.cards(Subjects.sourceCard()),
                new ConditionalEffect(HappenedThisWay.exiled(), new QueueReflexiveAbilityEffect(
                        new PutCardsIntoHandEffect(Subjects.targetGraveyardCards(
                                new CardTruePredicate(),
                                GraveyardSearchScope.CONTROLLERS_GRAVEYARD, new OpponentsWithAtLeastPoisonCounters(3)))))));
    }
}
