package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.CardSubject;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyBecomeCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantKeywordsToTriggeringCardEffect;
import com.github.laxika.magicalvibes.model.effect.SeekLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "YECL", collectorNumber = "17")
public class WildgroveSummoner extends Card {

    public WildgroveSummoner() {
        var forest = new CardSubtypePredicate(CardSubtype.FOREST);
        CardSubject inHand = Subjects.cardsInYourHand(forest);
        CardSubject inLibrary = Subjects.cardsInYourLibrary(forest);
        var treefolk = new PerpetuallyBecomeCreatureEffect(3, 4, CardSubtype.TREEFOLK);
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                treefolk.to(inHand),
                PerpetuallyGrantKeywordsToTriggeringCardEffect.toCards(inHand, Keyword.REACH, Keyword.HASTE),
                treefolk.to(inLibrary),
                PerpetuallyGrantKeywordsToTriggeringCardEffect.toCards(inLibrary, Keyword.REACH, Keyword.HASTE));
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                new SeekLibraryEffect(2, forest, LibrarySearchDestination.BATTLEFIELD));
    }
}
