package com.github.laxika.magicalvibes.cards.g;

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

@CardRegistration(set = "M20", collectorNumber = "143")
@CardRegistration(set = "APC", collectorNumber = "62")
@CardRegistration(set = "DD1", collectorNumber = "40")
@CardRegistration(set = "VMA", collectorNumber = "171")
@CardRegistration(set = "EVG", collectorNumber = "40")
@CardRegistration(set = "DDT", collectorNumber = "48")
@CardRegistration(set = "SLD", collectorNumber = "927")
@CardRegistration(set = "SLD", collectorNumber = "1616")
public class GoblinRingleader extends Card {

    public GoblinRingleader() {
        // When Goblin Ringleader enters, reveal the top four cards of your library. Put all Goblin
        // cards revealed this way into your hand and the rest on the bottom of your library in any order.
        CardPredicate toHand = new CardAnyOfPredicate(List.of(
                new CardSubtypePredicate(CardSubtype.GOBLIN),
                new CardKeywordPredicate(Keyword.CHANGELING)));
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new Fixed(4)),
                new PutCardsIntoHandEffect(Subjects.revealedThisWay(toHand)),
                PutCardsIntoLibraryEffect.onBottom(Subjects.restRevealedThisWay(toHand)));
    }
}
