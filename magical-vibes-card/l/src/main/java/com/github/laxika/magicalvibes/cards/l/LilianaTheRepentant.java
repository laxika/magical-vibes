package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.GraveyardChoiceDestination;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnCardFromGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "231")
public class LilianaTheRepentant extends Card {

    public LilianaTheRepentant() {
        // Whenever another creature or planeswalker you control enters, mill two cards.
        addTrigger(Triggers.enters(Triggers.CREATURE_OR_PLANESWALKER, ObjectRelation.ANOTHER_YOU_CONTROL),
                new MillEffect(2, Subjects.you()));

        // Exhaust — {5}{B}: Return target creature or planeswalker card from your graveyard to the
        // battlefield. Put a +1/+1 counter on Liliana. Activate only as a sorcery.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{5}{B}",
                List.of(
                        ReturnCardFromGraveyardEffect.builder()
                                .destination(GraveyardChoiceDestination.BATTLEFIELD)
                                .filter(new CardAnyOfPredicate(List.of(
                                        new CardTypePredicate(CardType.CREATURE),
                                        new CardTypePredicate(CardType.PLANESWALKER))))
                                .targetGraveyard(true)
                                .build(),
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)),
                "Exhaust — {5}{B}: Return target creature or planeswalker card from your graveyard to the"
                        + " battlefield. Put a +1/+1 counter on Liliana. Activate only as a sorcery."
                        + " (Activate each exhaust ability only once.)",
                ActivationTimingRestriction.SORCERY_SPEED
        ).withMaxActivationsPerGame(1).withExhaust());
    }
}
