package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "OTC", collectorNumber = "11")
@CardRegistration(set = "OTC", collectorNumber = "47")
public class SandScout extends Card {

    public SandScout() {
        // When this creature enters, if an opponent controls more lands than you, search your
        // library for a Desert card, put it onto the battlefield tapped, then shuffle.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.anOpponentHasMore(PermanentCount.landsYouControl())),
                new SearchLibraryEffect(new CardSubtypePredicate(CardSubtype.DESERT),
                        LibrarySearchDestination.BATTLEFIELD_TAPPED));

        // Whenever one or more land cards are put into your graveyard from anywhere, create a 1/1
        // red, green, and white Sand Warrior creature token. This ability triggers only once each turn.
        addTrigger(Triggers.putIntoGraveyardFromAnywhere(Triggers.LAND_CARD, ObjectRelation.YOU_OWN),
                TriggerOptions.DEFAULT.withLimit(TriggerLimit.ONCE_EACH_TURN),
                new CreateTokenEffect("Sand Warrior", 1, 1,
                        CardColor.RED, Set.of(CardColor.RED, CardColor.GREEN, CardColor.WHITE),
                        List.of(CardSubtype.WARRIOR)));
    }
}
