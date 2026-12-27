package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardPredicateUtils;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "C18", collectorNumber = "133")
public class BorderlandExplorer extends Card {

    public BorderlandExplorer() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                ChooseCardEffect.upTo(Subjects.cardsInHands(Subjects.eachPlayer(), null), 1, "a card to discard")
                        .eachChooses(Subjects.eachPlayer()),
                new DiscardCardsEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                new SearchLibraryEffect(CardPredicateUtils.basicLand(), LibrarySearchDestination.HAND)
                        .searchedBy(Subjects.playersThisWay(StepKind.DISCARD)).mayChooseToSearch());
    }
}
