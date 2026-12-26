package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ALA", collectorNumber = "16")
@CardRegistration(set = "ORI", collectorNumber = "21")
@CardRegistration(set = "DDG", collectorNumber = "6")
@CardRegistration(set = "SLD", collectorNumber = "1045")
@CardRegistration(set = "PIO", collectorNumber = "21")
@CardRegistration(set = "MOC", collectorNumber = "193")
@CardRegistration(set = "C21", collectorNumber = "95")
@CardRegistration(set = "C20", collectorNumber = "93")
@CardRegistration(set = "MIC", collectorNumber = "88")
@CardRegistration(set = "VOC", collectorNumber = "92")
public class KnightOfTheWhiteOrchid extends Card {

    public KnightOfTheWhiteOrchid() {
        // When this creature enters, if an opponent controls more lands than you, you may search
        // your library for a Plains card, put it onto the battlefield, then shuffle.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.anOpponentHasMore(PermanentCount.landsYouControl())),
                new MayEffect(
                        new SearchLibraryEffect(new CardSubtypePredicate(CardSubtype.PLAINS),
                                LibrarySearchDestination.BATTLEFIELD),
                        "Search your library for a Plains card?"));
    }
}
