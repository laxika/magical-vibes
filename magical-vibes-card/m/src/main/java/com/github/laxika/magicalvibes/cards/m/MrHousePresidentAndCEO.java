package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.TreasureManaSpentToActivate;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.RollDiceEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "PIP", collectorNumber = "7")
@CardRegistration(set = "PIP", collectorNumber = "421")
@CardRegistration(set = "PIP", collectorNumber = "535")
@CardRegistration(set = "PIP", collectorNumber = "949")
public class MrHousePresidentAndCEO extends Card {

    public MrHousePresidentAndCEO() {
        CreateTokenEffect robot = CreateTokenEffect.colorlessCreature("Robot", 3, 3, CardSubtype.ROBOT)
                .withTypes(CardType.ARTIFACT);

        addTrigger(Triggers.youRollDie(),
                TriggerOptions.DEFAULT.withEventCondition(Conditions.eventValueAtLeast(4)),
                SequenceEffect.of(
                        new ConditionalEffect(
                                new NotCondition(Conditions.eventValueAtLeast(6)),
                                robot),
                        new ConditionalEffect(
                                Conditions.eventValueAtLeast(6),
                                robot.withSimultaneousTokens(
                                        List.of(CreateTokenEffect.ofTreasureToken(1))))));

        addActivatedAbility(new ActivatedAbility(
                true,
                "{4}",
                List.of(new RollDiceEffect(new Sum(new Fixed(1), new TreasureManaSpentToActivate()), 6)),
                "{4}, {T}: Roll a six-sided die plus an additional six-sided die for each mana from Treasures spent to activate this ability."
        ));
    }
}
