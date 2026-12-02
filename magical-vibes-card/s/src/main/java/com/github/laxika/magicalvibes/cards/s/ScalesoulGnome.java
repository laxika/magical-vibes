package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.ConjureCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ConjureDestination;
import com.github.laxika.magicalvibes.model.effect.DiscoverEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.StackEntryCastFromZonePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "YLCI", collectorNumber = "28")
public class ScalesoulGnome extends Card {

    public ScalesoulGnome() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(), new DiscoverEffect(new EventValue()));

        // "Whenever you play a card from exile": the spell cast from exile, or the land card played from it.
        addTrigger(Triggers.youCastSpell().withStackEntryFilter(new StackEntryCastFromZonePredicate(Zone.EXILE)),
                ConjureCardsEffect.duplicateOf(Subjects.triggeringSpell(), ConjureDestination.intoHand()));
        addTrigger(Triggers.youPlayLand().playedFrom(Zone.EXILE),
                ConjureCardsEffect.duplicateOf(Subjects.triggeringCards(), ConjureDestination.intoHand()));
    }
}
