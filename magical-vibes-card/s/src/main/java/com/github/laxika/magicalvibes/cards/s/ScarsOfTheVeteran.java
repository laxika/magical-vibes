package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.ExileCardsFromHandCastingCost;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PreventionRider;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;

import java.util.List;

@CardRegistration(set = "ALL", collectorNumber = "16")
@CardRegistration(set = "CST", collectorNumber = "4")
@CardRegistration(set = "CST", collectorNumber = "16")
@CardRegistration(set = "ME2", collectorNumber = "34")
public class ScarsOfTheVeteran extends Card {

    public ScarsOfTheVeteran() {
        // You may exile a white card from your hand rather than pay this spell's mana cost.
        addCastingOption(new AlternateHandCast(List.of(
                new ExileCardsFromHandCastingCost(new CardColorPredicate(CardColor.WHITE), "white"))));

        // Prevent the next 7 damage that would be dealt to any target this turn. If it's a
        // creature, put a +0/+1 counter on it for each 1 damage prevented this way at the
        // beginning of the next end step.
        addSpellEffect(PreventDamageEffect.nextToTarget(7).andThen(PreventionRider.forEachRecipient(
                new PutCountersEffect(Subjects.triggering(), CounterType.PLUS_ZERO_PLUS_ONE, new EventValue())).atNextEndStep()));
    }
}
