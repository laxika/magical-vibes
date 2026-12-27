package com.github.laxika.magicalvibes.cards.n;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

@CardRegistration(set = "ORI", collectorNumber = "190")
@CardRegistration(set = "PIO", collectorNumber = "348")
@CardRegistration(set = "C17", collectorNumber = "155")
public class NissasPilgrimage extends Card {

    public NissasPilgrimage() {
        // Search your library for up to two basic Forest cards, reveal those cards, and put one
        // onto the battlefield tapped and the rest into your hand. Then shuffle.
        // Spell mastery — If there are two or more instant and/or sorcery cards in your graveyard,
        // search your library for up to three basic Forest cards instead of two.
        addSpellEffect(new ConditionalReplacementEffect(
                Conditions.cardsInGraveyardAtLeast(2, CardPredicateUtils.instantOrSorcery()),
                searchForForests(2), searchForForests(3)));
    }

    private static SearchLibraryEffect searchForForests(int count) {
        return new SearchLibraryEffect(new Fixed(count), CardPredicateUtils.basicLand(CardSubtype.FOREST),
                LibrarySearchDestination.BATTLEFIELD_TAPPED).withOthersTo(LibrarySearchDestination.HAND);
    }
}
