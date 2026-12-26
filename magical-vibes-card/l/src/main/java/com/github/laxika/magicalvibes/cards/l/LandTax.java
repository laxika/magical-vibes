package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "4ED", collectorNumber = "34")
@CardRegistration(set = "BRB", collectorNumber = "35")
@CardRegistration(set = "LEG", collectorNumber = "26")
@CardRegistration(set = "ME3", collectorNumber = "17")
@CardRegistration(set = "2XM", collectorNumber = "20")
@CardRegistration(set = "WOT", collectorNumber = "9")
@CardRegistration(set = "WOT", collectorNumber = "66")
@CardRegistration(set = "WOT", collectorNumber = "86")
@CardRegistration(set = "SOC", collectorNumber = "153")
@CardRegistration(set = "SLZ", collectorNumber = "5")
@CardRegistration(set = "SLZ", collectorNumber = "126")
@CardRegistration(set = "SLZ", collectorNumber = "247")
@CardRegistration(set = "CMM", collectorNumber = "37")
@CardRegistration(set = "CMM", collectorNumber = "464")
public class LandTax extends Card {

    public LandTax() {
        // At the beginning of your upkeep, if an opponent controls more lands than you, you may
        // search your library for up to three basic land cards, reveal them, put them into your
        // hand, then shuffle.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU),
                TriggerOptions.DEFAULT.withInterveningIf(Conditions.anOpponentHasMore(PermanentCount.landsYouControl())),
                new MayEffect(new SearchLibraryEffect(new Fixed(3), CardPredicateUtils.basicLand(),
                        LibrarySearchDestination.HAND),
                        "Search your library for up to three basic land cards?"));
    }
}
