package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConjureCardNamedIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SeekLibraryToHandEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ToxicEffect;
import com.github.laxika.magicalvibes.model.filter.CardNotPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "YONE", collectorNumber = "4")
public class NornsFetchling extends Card {

    public NornsFetchling() {
        addStaticEffect(new ToxicEffect(1));

        ConjureCardNamedIntoHandEffect conjurePlains =
                new ConjureCardNamedIntoHandEffect("LEA", "286", false);
        SeekLibraryToHandEffect seekNonland = new SeekLibraryToHandEffect(
                new CardNotPredicate(new CardTypePredicate(CardType.LAND)));

        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                new ConditionalEffect(Conditions.anOpponent(Conditions.poisonCountersAtLeast(3)),
                        new MayEffect(seekNonland, "Seek a nonland card instead?", conjurePlains)),
                new ConditionalEffect(new NotCondition(Conditions.anOpponent(Conditions.poisonCountersAtLeast(3))), conjurePlains)
        ));
    }
}
