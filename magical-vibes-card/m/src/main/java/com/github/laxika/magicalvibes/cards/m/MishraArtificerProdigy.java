package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardSharesNameWithTriggeringSpellPredicate;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "TSP", collectorNumber = "243")
public class MishraArtificerProdigy extends Card {

    public MishraArtificerProdigy() {
        addTrigger(Triggers.youCastSpell().withFilter(new CardTypePredicate(CardType.ARTIFACT)), new MayEffect(
                new SearchLibraryEffect(new CardSharesNameWithTriggeringSpellPredicate(),
                        LibrarySearchDestination.BATTLEFIELD).andOrIn(Zone.GRAVEYARD, Zone.HAND),
                "Search your graveyard, hand, and/or library for a card with the same name as that spell and put it onto the battlefield?"));
    }
}
