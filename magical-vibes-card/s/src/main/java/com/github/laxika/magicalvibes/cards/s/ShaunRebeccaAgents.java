package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.MillEffect;
import com.github.laxika.magicalvibes.model.effect.QueueReflexiveAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ACR", collectorNumber = "64")
public class ShaunRebeccaAgents extends Card {

    public ShaunRebeccaAgents() {
        // When Shaun & Rebecca enters, search your graveyard, hand, and library for The Animus
        // and put it onto the battlefield, then shuffle.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new SearchLibraryEffect(new CardNamedPredicate("The Animus"),
                        LibrarySearchDestination.BATTLEFIELD).inGraveyardHandAndLibrary());

        // {T}: Add {C}. When you do, mill two cards.
        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new AwardManaEffect(ManaColor.COLORLESS),
                        new QueueReflexiveAbilityEffect(new MillEffect(2, Subjects.you()))),
                "{T}: Add {C}. When you do, mill two cards."
        ));
    }
}
