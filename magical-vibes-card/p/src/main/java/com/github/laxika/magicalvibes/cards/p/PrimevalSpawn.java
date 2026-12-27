package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.CastCardsWithoutPayingManaCostEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfIfUncastOrUnpaidEffect;
import com.github.laxika.magicalvibes.model.effect.ExileTopCardOfOwnLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "DMC", collectorNumber = "13")
@CardRegistration(set = "DMC", collectorNumber = "89")
public class PrimevalSpawn extends Card {

    public PrimevalSpawn() {
        addStaticEffect(new ExileSelfIfUncastOrUnpaidEffect());
        addTrigger(Triggers.leavesBattlefield(ObjectRelation.THIS),
                ExileTopCardOfOwnLibraryEffect.of(Subjects.you(), 10),
                CastCardsWithoutPayingManaCostEffect.anyNumber(Subjects.cardsThisWay(StepKind.EXILE))
                        .withTotalManaValueAtMost(new Fixed(10)));
    }
}
