package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardManaValueAtMostSourcePowerPredicate;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "PIP", collectorNumber = "114")
@CardRegistration(set = "PIP", collectorNumber = "424")
@CardRegistration(set = "PIP", collectorNumber = "642")
@CardRegistration(set = "PIP", collectorNumber = "952")
public class PaladinElizabethTaggerdy extends Card {

    public PaladinElizabethTaggerdy() {
        // Battalion — Whenever this creature and at least two other creatures attack,
        // draw a card, then you may put a creature card with mana value up to this creature's
        // power from your hand onto the battlefield tapped and attacking.
        CardAllOfPredicate creatureWithinPower = new CardAllOfPredicate(List.of(
                new CardTypePredicate(CardType.CREATURE),
                new CardManaValueAtMostSourcePowerPredicate()));
        addTrigger(Triggers.attacks(),
                TriggerOptions.DEFAULT.withEventCondition(Conditions.attackersAtLeast(3)),
                SequenceEffect.of(
                        new DrawCardEffect(),
                        new MayEffect(
                                PutCardsOntoBattlefieldEffect.fromYourHand(creatureWithinPower, "a creature card",
                                        PutCardsOntoBattlefieldEffect::enteringTappedAndAttacking),
                                "Put a creature card with mana value up to this creature's power from your hand onto the battlefield tapped and attacking?")));
    }
}
