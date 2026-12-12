package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.EmpowerNextCreatureSpellThisTurnEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.filter.CardTruePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "44")
public class TheoristsProxy extends Card {

    public TheoristsProxy() {
        // When this creature enters, empower Jace 3.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new EmpowerJaceEffect(3));

        // {U}, Sacrifice this creature: The next spell you cast this turn can't be countered.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{U}",
                List.of(new SacrificeSelfCost(),
                        EmpowerNextCreatureSpellThisTurnEffect.cantBeCountered(new CardTruePredicate())),
                "{U}, Sacrifice this creature: The next spell you cast this turn can't be countered."));
    }
}
