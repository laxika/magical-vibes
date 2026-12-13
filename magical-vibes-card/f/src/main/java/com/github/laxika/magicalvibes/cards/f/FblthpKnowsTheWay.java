package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.amount.BasicLandTypesAmongControlledLands;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.XValue;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SetPowerToughnessToAmountEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "258")
public class FblthpKnowsTheWay extends Card {

    public FblthpKnowsTheWay() {
        // Domain — Fblthp's power is equal to the number of basic land types among lands you control.
        addStaticEffect(new SetPowerToughnessToAmountEffect(new BasicLandTypesAmongControlledLands(), new Fixed(2)));

        // When Fblthp enters, search your library for up to X basic land cards with different names,
        // reveal them, put them into your hand, then shuffle.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new SearchLibraryEffect(
                new XValue(),
                CardPredicateUtils.basicLand(),
                LibrarySearchDestination.HAND,
                null,
                true));
    }
}
