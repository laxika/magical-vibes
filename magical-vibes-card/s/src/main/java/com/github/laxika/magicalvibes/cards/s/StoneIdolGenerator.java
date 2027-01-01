package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EnergyCountersEffect;
import com.github.laxika.magicalvibes.model.effect.PayEnergyCost;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "M3C", collectorNumber = "77")
@CardRegistration(set = "M3C", collectorNumber = "129")
public class StoneIdolGenerator extends Card {

    public StoneIdolGenerator() {
        addTrigger(Triggers.creatureYouControlAttacks(), new EnergyCountersEffect(1));

        addActivatedAbility(new ActivatedAbility(
                true,
                null,
                List.of(
                        new PayEnergyCost(6),
                        CreateTokenEffect.colorlessCreature("Construct", 6, 12, CardSubtype.CONSTRUCT)
                                .withTypes(CardType.ARTIFACT).withKeywords(Keyword.TRAMPLE)
                ),
                "Pay six {E}: Create a 6/12 colorless Construct artifact creature token with trample.",
                ActivationTimingRestriction.SORCERY_SPEED
        ).withActivationCondition(Conditions.energyAtLeast(6),
                "You need at least six energy counters to activate this ability."));
    }
}
