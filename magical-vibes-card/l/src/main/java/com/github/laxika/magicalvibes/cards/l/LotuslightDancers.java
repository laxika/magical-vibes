package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardColorPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TDM", collectorNumber = "204")
public class LotuslightDancers extends Card {

    public LotuslightDancers() {
        // When this creature enters, search your library for a black card, a green card, and a blue card.
        // Put those cards into your graveyard, then shuffle.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new SearchLibraryEffect(
                new CardColorPredicate(CardColor.BLACK), LibrarySearchDestination.GRAVEYARD).andFor(
                new CardColorPredicate(CardColor.GREEN), new CardColorPredicate(CardColor.BLUE)));
    }
}
