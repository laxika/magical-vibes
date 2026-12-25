package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StackEntryType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.filter.StackEntryTypeInPredicate;

import java.util.Set;

@CardRegistration(set = "ZNR", collectorNumber = "45")
public class Anticognition extends Card {

    public Anticognition() {
        target(new StackEntryPredicateTargetFilter(
                new StackEntryTypeInPredicate(Set.of(
                        StackEntryType.CREATURE_SPELL,
                        StackEntryType.PLANESWALKER_SPELL
                )),
                "Target must be a creature or planeswalker spell."
        )).addSpellEffect(new ConditionalReplacementEffect(
                Conditions.anOpponent(Conditions.cardsInGraveyardAtLeast(8)),
                UnlessPaysEffect.counterUnlessPays(2),
                SequenceEffect.of(new CounterSpellEffect(), new ScryEffect(2))
        ));
    }
}
