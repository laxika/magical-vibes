package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.condition.SourceUntapped;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;

import java.util.List;

@CardRegistration(set = "DST", collectorNumber = "153")
@CardRegistration(set = "TD2", collectorNumber = "31")
@CardRegistration(set = "C13", collectorNumber = "267")
@CardRegistration(set = "CMA", collectorNumber = "237")
@CardRegistration(set = "ARC", collectorNumber = "122")
public class Thunderstaff extends Card {

    public Thunderstaff() {
        addStaticEffect(new ConditionalEffect(new SourceUntapped(), PreventDamageToRecipientsEffect.toYou()
                .from(new PermanentIsCreaturePredicate())
                .combatOnly()
                .preventing(1)));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                List.of(BoostEffect.allCreatures(1, 0, new PermanentIsAttackingPredicate())),
                "{2}, {T}: Attacking creatures get +1/+0 until end of turn."
        ));
    }
}
