package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.model.filter.CardPredicate;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.filter.CardAnyOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardKeywordPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ORI", collectorNumber = "199")
@CardRegistration(set = "APC", collectorNumber = "87")
@CardRegistration(set = "DD1", collectorNumber = "12")
@CardRegistration(set = "EVG", collectorNumber = "12")
@CardRegistration(set = "GN3", collectorNumber = "107")
@CardRegistration(set = "KHC", collectorNumber = "75")
public class SylvanMessenger extends Card {

    public SylvanMessenger() {
        // When Sylvan Messenger enters, reveal the top four cards of your library. Put all Elf cards
        // revealed this way into your hand and the rest on the bottom of your library in any order.
        CardPredicate toHand = new CardAnyOfPredicate(List.of(
                new CardSubtypePredicate(CardSubtype.ELF),
                new CardKeywordPredicate(Keyword.CHANGELING)));
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new Fixed(4)),
                new PutCardsIntoHandEffect(Subjects.revealedThisWay(toHand)),
                PutCardsIntoLibraryEffect.onBottom(Subjects.restRevealedThisWay(toHand)));
    }
}
