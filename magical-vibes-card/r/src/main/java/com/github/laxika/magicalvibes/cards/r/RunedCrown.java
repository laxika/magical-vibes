package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.effect.AttachedBoostEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.ShuffleLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.CardCouldEnchantPredicate;
import com.github.laxika.magicalvibes.model.filter.CardSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "KHM", collectorNumber = "245")
public class RunedCrown extends Card {

    public RunedCrown() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                SequenceEffect.of(
                        new SearchLibraryEffect(new CardAllOfPredicate(List.of(
                                new CardSubtypePredicate(CardSubtype.RUNE),
                                new CardCouldEnchantPredicate(Subjects.source()))),
                                LibrarySearchDestination.KEEP_IN_LIBRARY, null, false).andOrIn(Zone.GRAVEYARD, Zone.HAND),
                        new PutCardsOntoBattlefieldEffect(Subjects.foundThisWay()).attachedTo(Subjects.source()),
                        ShuffleLibraryEffect.ifSearchedThisWay()),
                "Search your library, hand, and/or graveyard for a Rune card?"));
        addStaticEffect(new AttachedBoostEffect(
                new Fixed(1), new Fixed(1), Subjects.attachedCreature()));
        addActivatedAbility(new EquipActivatedAbility("{2}"));
    }
}
