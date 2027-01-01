package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSameNameAsSourcePredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "SLD", collectorNumber = "2363")
public class PiratedCopy extends Card {

    public PiratedCopy() {
        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentIsCreaturePredicate(), "creature")
                .except(CopyExceptions.withSubtypes(CardSubtype.PIRATE)
                        .alsoWithAbilities(new TriggeredAbility(Triggers.creatureDealsCombatDamageToPlayer()
                                .withFilter(new PermanentHasSameNameAsSourcePredicate()),
                                new DrawCardEffect(1)))));
    }
}
