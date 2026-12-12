package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.condition.HappenedThisWay;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;

@CardRegistration(set = "FRA", collectorNumber = "131")
public class EntrustTheSpark extends Card {

    public EntrustTheSpark() {
        // You may sacrifice a planeswalker. If you do, search your library for a planeswalker
        // card, put it onto the battlefield, then shuffle.
        addSpellEffect(new MayEffect(SequenceEffect.of(
                new SacrificePermanentsEffect(1, new PermanentIsPlaneswalkerPredicate(), Subjects.you()),
                new ConditionalEffect(HappenedThisWay.sacrificed(), new SearchLibraryEffect(
                        new CardTypePredicate(CardType.PLANESWALKER), LibrarySearchDestination.BATTLEFIELD))),
                "Sacrifice a planeswalker to search for a planeswalker card?"));
    }
}
