package com.github.laxika.magicalvibes.cards.o;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ReturnCardExiledWithSourceToBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "BIG", collectorNumber = "18")
public class OmenpathJourney extends Card {

    public OmenpathJourney() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new SearchLibraryEffect(new Fixed(5), new CardTypePredicate(CardType.LAND),
                        LibrarySearchDestination.EXILE_WITH_SOURCE, null, true));
        addTrigger(Triggers.endStep(ActivePlayer.YOU),
                new ReturnCardExiledWithSourceToBattlefieldEffect(
                        null, false, null, true, false, true));
    }
}
