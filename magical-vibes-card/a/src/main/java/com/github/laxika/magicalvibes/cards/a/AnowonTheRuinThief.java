package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SLD", collectorNumber = "1568")
@CardRegistration(set = "ZNC", collectorNumber = "1")
@CardRegistration(set = "ZNC", collectorNumber = "7")
public class AnowonTheRuinThief extends Card {

    public AnowonTheRuinThief() {
        // Other Rogues you control get +1/+1.
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.otherCreaturesYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.ROGUE)));

        // Whenever one or more Rogues you control deal combat damage to a player, that player mills
        // a card for each 1 damage dealt. If the player mills at least one creature card this way,
        // draw a card.
        addTrigger(Triggers.creatureYouControlDealsCombatDamageToPlayer()
                        .withFilter(new PermanentHasSubtypePredicate(CardSubtype.ROGUE)),
                TriggerOptions.ONE_OR_MORE,
                new MillEffect(new EventValue(), Subjects.triggeringPlayer()),
                new ConditionalEffect(HappenedThisWay.toACard(StepKind.MILL, new CardTypePredicate(CardType.CREATURE)),
                        new DrawCardEffect()));
    }
}
