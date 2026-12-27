package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;

@CardRegistration(set = "CON", collectorNumber = "102")
@CardRegistration(set = "V16", collectorNumber = "3")
@CardRegistration(set = "A25", collectorNumber = "202")
public class Conflux extends Card {

    public Conflux() {
        addSpellEffect(new SearchLibraryEffect(new CardColorPredicate(CardColor.WHITE)).andFor(
                new CardColorPredicate(CardColor.BLUE), new CardColorPredicate(CardColor.BLACK),
                new CardColorPredicate(CardColor.RED), new CardColorPredicate(CardColor.GREEN)));
    }
}
