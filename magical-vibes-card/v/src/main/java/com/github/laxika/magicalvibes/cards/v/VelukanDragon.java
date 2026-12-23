package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.RollDiceEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MB2", collectorNumber = "145")
public class VelukanDragon extends Card {

    public VelukanDragon() {
        RollDiceEffect roll = new RollDiceEffect(6, List.of(
                BoostEffect.self(0, 0),
                BoostEffect.self(1, 0),
                BoostEffect.self(2, 0),
                BoostEffect.self(3, 0),
                BoostEffect.self(4, 0),
                BoostEffect.self(5, 0)
        ));
        addTrigger(List.of(Triggers.attacks(), Triggers.blocks()), TriggerOptions.ONE_OR_MORE, roll);
    }
}
