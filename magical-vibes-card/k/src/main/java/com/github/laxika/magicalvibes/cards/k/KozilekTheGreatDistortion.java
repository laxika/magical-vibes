package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CardsInHand;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Max;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.condition.CardsInHandAtMost;
import com.github.laxika.magicalvibes.model.effect.CounterSpellEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.filter.StackEntryManaValueEqualsXPredicate;
import com.github.laxika.magicalvibes.model.filter.StackEntryPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "OGW", collectorNumber = "4")
@CardRegistration(set = "SLD", collectorNumber = "493")
@CardRegistration(set = "EA2", collectorNumber = "1")
@CardRegistration(set = "CMM", collectorNumber = "2")
@CardRegistration(set = "CMM", collectorNumber = "452")
@CardRegistration(set = "CMM", collectorNumber = "668")
public class KozilekTheGreatDistortion extends Card {

    public KozilekTheGreatDistortion() {
        CardsInHand cardsInHand = new CardsInHand(CountScope.CONTROLLER);
        addTrigger(Triggers.youCastThisSpell(),
                TriggerOptions.DEFAULT.withInterveningIf(new CardsInHandAtMost(6)),
                new DrawCardEffect(new Max(new Fixed(0), new Sum(new Fixed(7), new Scaled(cardsInHand, -1)))));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new DiscardCardTypeCost(null, null, false, 1, false, true),
                        new CounterSpellEffect()),
                "Discard a card with mana value X: Counter target spell with mana value X.",
                new StackEntryPredicateTargetFilter(new StackEntryManaValueEqualsXPredicate(),
                        "Target spell's mana value must equal X.")
        ));
    }
}
