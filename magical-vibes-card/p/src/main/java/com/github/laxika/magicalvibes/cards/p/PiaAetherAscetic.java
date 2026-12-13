package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "FRA", collectorNumber = "264")
public class PiaAetherAscetic extends Card {

    public PiaAetherAscetic() {
        // "When Pia enters, you may discard a card. If you do, search your library for an enchantment
        // card, reveal it, put it into your hand, then shuffle." The discard is paid as the ability
        // resolves and gates the tutor.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                UnlessPaysEffect.youMayPay(new DiscardCardTypeCost(null, null),
                        new SearchLibraryEffect(new CardTypePredicate(CardType.ENCHANTMENT),
                                LibrarySearchDestination.HAND)));
    }
}
