package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;

@CardRegistration(set = "9ED", collectorNumber = "15")
@CardRegistration(set = "POR", collectorNumber = "17")
@CardRegistration(set = "STA", collectorNumber = "6")
@CardRegistration(set = "C14", collectorNumber = "73")
public class GiftOfEstates extends Card {

    public GiftOfEstates() {
        // If an opponent controls more lands than you, search your library for up to three
        // Plains cards, reveal them, put them into your hand, then shuffle.
        addSpellEffect(new ConditionalEffect(Conditions.anOpponentHasMore(PermanentCount.landsYouControl()),
                new SearchLibraryEffect(new Fixed(3), new CardSubtypePredicate(CardSubtype.PLAINS),
                        LibrarySearchDestination.HAND)));
    }
}
