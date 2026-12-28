package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.amount.TargetSpellManaValue;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "XLN", collectorNumber = "165")
@CardRegistration(set = "C21", collectorNumber = "180")
@CardRegistration(set = "BLC", collectorNumber = "116")
@CardRegistration(set = "SCD", collectorNumber = "159")
public class SunbirdsInvocation extends Card {

    public SunbirdsInvocation() {
        addTrigger(Triggers.youCastSpell().castFrom(Zone.HAND),
                RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new TargetSpellManaValue()),
                CastCardsWithoutPayingManaCostEffect.upTo(1, Subjects.revealedThisWay())
                        .eachWithManaValueAtMost(new TargetSpellManaValue()),
                PutCardsIntoLibraryEffect.onBottomInRandomOrder(Subjects.revealedThisWay()));
    }
}
