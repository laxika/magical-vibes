package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.CardsInGraveyard;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.RemoveCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

@CardRegistration(set = "ISD", collectorNumber = "121")
@CardRegistration(set = "DDQ", collectorNumber = "66")
@CardRegistration(set = "SCD", collectorNumber = "113")
public class UnbreathingHorde extends Card {

    public UnbreathingHorde() {
        // Unbreathing Horde enters the battlefield with a +1/+1 counter on it for each
        // other Zombie you control and each Zombie card in your graveyard.
        // (It isn't on the battlefield yet while the amount is evaluated, so the
        // battlefield count naturally covers only the *other* Zombies.)
        addStaticEffect(new EnterWithCountersEffect(
                CounterType.PLUS_ONE_PLUS_ONE,
                new Sum(
                        new PermanentCount(new PermanentHasSubtypePredicate(CardSubtype.ZOMBIE), CountScope.CONTROLLER),
                        new CardsInGraveyard(new CardSubtypePredicate(CardSubtype.ZOMBIE), CountScope.CONTROLLER))));

        // If damage would be dealt to Unbreathing Horde, prevent that damage and
        // remove a +1/+1 counter from it.
        addStaticEffect(PreventDamageEffect.to(Subjects.source()).andThen(PreventionRider.of(
                RemoveCountersEffect.fromSelf(CounterType.PLUS_ONE_PLUS_ONE, 1)).countingUnpreventable()));
    }
}
