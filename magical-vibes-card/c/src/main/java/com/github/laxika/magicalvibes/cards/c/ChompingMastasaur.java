package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SeekLibraryToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "YDFT", collectorNumber = "12")
public class ChompingMastasaur extends Card {

    public ChompingMastasaur() {
        var nonlandCard = new CardNotPredicate(new CardTypePredicate(CardType.LAND));
        var discardThenSeekAndDamage = SequenceEffect.of(
                new DiscardEffect(1, Subjects.you()),
                new SeekLibraryToHandEffect(nonlandCard),
                new ConditionalEffect(HappenedThisWay.discarded(), QueueReflexiveAbilityEffect.withEventValue(
                        DealDamageEffect.toAnyTarget(new EventValue()), AmountThisWay.discardedManaValue())));

        addTrigger(Triggers.enters(ObjectRelation.THIS), discardThenSeekAndDamage);
        addTrigger(Triggers.attacks(), discardThenSeekAndDamage);
    }
}
