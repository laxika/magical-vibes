package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardCouldEnchantPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "M15", collectorNumber = "5")
public class BoonweaverGiant extends Card {

    public BoonweaverGiant() {
        // An Aura that couldn't enchant the Giant isn't found (its ruling; CR 303.4i).
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(SequenceEffect.of(
                new SearchLibraryEffect(new CardCouldEnchantPredicate(Subjects.source()),
                        LibrarySearchDestination.KEEP_IN_LIBRARY, null, false).andOrIn(Zone.GRAVEYARD, Zone.HAND),
                new PutCardsOntoBattlefieldEffect(Subjects.foundThisWay()).attachedTo(Subjects.source()),
                ShuffleLibraryEffect.ifSearchedThisWay()),
                "Search your graveyard, hand, and/or library for an Aura card?"));
    }
}
