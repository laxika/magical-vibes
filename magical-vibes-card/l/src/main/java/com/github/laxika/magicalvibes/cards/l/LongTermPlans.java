package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "SCG", collectorNumber = "38")
public class LongTermPlans extends Card {

    public LongTermPlans() {
        addSpellEffect(new SearchLibraryEffect(null, LibrarySearchDestination.KEEP_IN_LIBRARY));
        addSpellEffect(PutCardsIntoLibraryEffect.nthFromTop(Subjects.foundThisWay(), 3));
    }
}
