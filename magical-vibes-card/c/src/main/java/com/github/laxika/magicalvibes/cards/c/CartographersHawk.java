package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;

@CardRegistration(set = "CMM", collectorNumber = "18")
@CardRegistration(set = "C20", collectorNumber = "24")
@CardRegistration(set = "SCD", collectorNumber = "10")
public class CartographersHawk extends Card {

    public CartographersHawk() {
        // "to a player who controls more lands than you" qualifies the event; it isn't rechecked
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                TriggerOptions.DEFAULT.withEventCondition(
                        Conditions.targetPlayerHasMore(PermanentCount.landsYouControl())),
                        SequenceEffect.of(ReturnToHandEffect.self(),
                                new ConditionalEffect(HappenedThisWay.returned(), new MayEffect(
                                        new SearchLibraryEffect(new CardSubtypePredicate(CardSubtype.PLAINS),
                                                LibrarySearchDestination.BATTLEFIELD_TAPPED),
                                        "Search your library for a Plains card?"))));
    }
}
