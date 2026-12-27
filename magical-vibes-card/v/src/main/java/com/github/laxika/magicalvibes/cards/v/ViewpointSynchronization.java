package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.ManaCastingCost;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Freerunning;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

import java.util.List;

@CardRegistration(set = "ACR", collectorNumber = "43")
public class ViewpointSynchronization extends Card {

    public ViewpointSynchronization() {
        addCastingOption(new AlternateHandCast(
                List.of(new ManaCastingCost("{2}{G}")), new Freerunning(), false));
        addSpellEffect(new SearchLibraryEffect(new Fixed(3), CardPredicateUtils.basicLand(),
                LibrarySearchDestination.BATTLEFIELD_TAPPED).withFirstTo(2, LibrarySearchDestination.HAND));
    }
}
