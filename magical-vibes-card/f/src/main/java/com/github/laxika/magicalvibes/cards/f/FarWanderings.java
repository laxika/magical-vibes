package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.condition.Condition;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;

@CardRegistration(set = "TOR", collectorNumber = "125")
@CardRegistration(set = "C18", collectorNumber = "145")
@CardRegistration(set = "C16", collectorNumber = "148")
@CardRegistration(set = "ZNC", collectorNumber = "66")
public class FarWanderings extends Card {

    public FarWanderings() {
        Condition threshold = Conditions.cardsInGraveyardAtLeast(7);
        addSpellEffect(new ConditionalEffect(new NotCondition(threshold),
                new SearchLibraryEffect(CardPredicateUtils.basicLand(), LibrarySearchDestination.BATTLEFIELD_TAPPED)));
        addSpellEffect(new ConditionalEffect(threshold,
                new SearchLibraryEffect(new Fixed(3), CardPredicateUtils.basicLand(),
                        LibrarySearchDestination.BATTLEFIELD_TAPPED, 3)));
    }
}
