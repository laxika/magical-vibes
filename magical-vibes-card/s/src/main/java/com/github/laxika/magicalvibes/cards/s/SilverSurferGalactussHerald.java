package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.LibrarySearchDestination;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.Duration;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.SearchLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.CardNamedPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "MSC", collectorNumber = "10")
@CardRegistration(set = "MSC", collectorNumber = "293")
public class SilverSurferGalactussHerald extends Card {

    public SilverSurferGalactussHerald() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new MayEffect(
                new SearchLibraryEffect(new CardNamedPredicate("Galactus, Devourer of Worlds"),
                        LibrarySearchDestination.HAND),
                "Search your library for a card named Galactus, Devourer of Worlds?"));

        target(TargetFilters.creature())
                .addTrigger(Triggers.dealsCombatDamageToPlayer(),
                        new ApplyRuleToPermanentEffect(
                                new MustAttackEffect().attacking(Subjects.triggeringPlayer()), Subjects.target(),
                                Duration.UNTIL_END_OF_YOUR_NEXT_TURN));
    }
}
