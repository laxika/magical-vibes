package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

import java.util.List;

@CardRegistration(set = "M21", collectorNumber = "246")
@CardRegistration(set = "M21", collectorNumber = "386")
@CardRegistration(set = "BLB", collectorNumber = "252")
@CardRegistration(set = "ELD", collectorNumber = "244")
@CardRegistration(set = "ELD", collectorNumber = "391")
@CardRegistration(set = "SOC", collectorNumber = "130")
@CardRegistration(set = "MSC", collectorNumber = "242")
@CardRegistration(set = "MSC", collectorNumber = "471")
@CardRegistration(set = "SLD", collectorNumber = "471")
@CardRegistration(set = "SLD", collectorNumber = "727")
@CardRegistration(set = "SLD", collectorNumber = "1534")
@CardRegistration(set = "TLE", collectorNumber = "57")
@CardRegistration(set = "TMC", collectorNumber = "67")
@CardRegistration(set = "EOC", collectorNumber = "60")
public class FabledPassage extends Card {

    public FabledPassage() {
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new SacrificeSelfCost(),
                        new SearchLibraryEffect(CardPredicateUtils.basicLand(),
                                LibrarySearchDestination.BATTLEFIELD_TAPPED),
                        new ConditionalEffect(
                                Conditions.controlsAtLeast(4, new PermanentIsLandPredicate()),
                                new UntapPermanentsEffect(Subjects.returnedThisResolution()))
                ),
                "{T}, Sacrifice this land: Search your library for a basic land card, put it onto the battlefield tapped, then shuffle. Then if you control four or more lands, untap that land."
        ));
    }
}
