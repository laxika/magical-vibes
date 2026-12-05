package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.CountScope;
import com.github.laxika.magicalvibes.model.amount.PoisonCounters;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GivePoisonCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "ONC", collectorNumber = "4")
@CardRegistration(set = "ONC", collectorNumber = "40")
public class VishgrazTheDoomhive extends Card {

    public VishgrazTheDoomhive() {
        addStaticEffect(BoostEffect.self(
                new PoisonCounters(CountScope.OPPONENTS), new PoisonCounters(CountScope.OPPONENTS)));

        addTrigger(Triggers.enters(ObjectRelation.THIS), new CreateTokenEffect(
                CardType.CREATURE,
                3,
                "Mite",
                1,
                1,
                null,
                null,
                List.of(CardSubtype.PHYREXIAN, CardSubtype.MITE),
                Set.of(Keyword.TOXIC),
                Set.of(CardType.ARTIFACT),
                false,
                false,
                List.of(
                        StaticAbility.of(new CantBlockEffect()),
                        new TriggeredAbility(Triggers.dealsCombatDamageToPlayer(),
                                new GivePoisonCountersEffect(1, Subjects.targetPlayer()))),
                List.of(),
                false,
                false,
                false,
                0,
                Set.of()
        ));
    }
}
