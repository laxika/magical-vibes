package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.EnterWithCountersEffect;
import com.github.laxika.magicalvibes.model.effect.RemoveCounterFromSourceCost;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

import java.util.List;

@CardRegistration(set = "MOR", collectorNumber = "122")
@CardRegistration(set = "IKO", collectorNumber = "152")
@CardRegistration(set = "HOP", collectorNumber = "72")
@CardRegistration(set = "DDR", collectorNumber = "9")
@CardRegistration(set = "CMD", collectorNumber = "154")
@CardRegistration(set = "MOC", collectorNumber = "296")
@CardRegistration(set = "NEC", collectorNumber = "116")
@CardRegistration(set = "ZNC", collectorNumber = "67")
@CardRegistration(set = "ARC", collectorNumber = "54")
@CardRegistration(set = "E01", collectorNumber = "64")
public class Fertilid extends Card {

    public Fertilid() {
        // This creature enters with two +1/+1 counters on it.
        addStaticEffect(new EnterWithCountersEffect(CounterType.PLUS_ONE_PLUS_ONE, new Fixed(2)));

        // {1}{G}, Remove a +1/+1 counter from this creature: Target player searches their library
        // for a basic land card, puts it onto the battlefield tapped, then shuffles.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{G}",
                List.of(
                        new RemoveCounterFromSourceCost(1, CounterType.PLUS_ONE_PLUS_ONE),
                        new SearchLibraryEffect(CardPredicateUtils.basicLand(),
                                LibrarySearchDestination.BATTLEFIELD_TAPPED).searchedBy(Subjects.targetPlayer())
                ),
                "{1}{G}, Remove a +1/+1 counter from Fertilid: Target player searches their library "
                        + "for a basic land card, puts it onto the battlefield tapped, then shuffles."
        ));
    }
}
