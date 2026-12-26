package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.PermanentCount;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;

@CardRegistration(set = "LGN", collectorNumber = "99")
@CardRegistration(set = "DDT", collectorNumber = "44")
@CardRegistration(set = "VMA", collectorNumber = "166")
public class GoblinGoon extends Card {

    public GoblinGoon() {
        PermanentCount creatures = PermanentCount.creaturesYouControl();
        addStaticEffect(CantAttackOrBlockUnlessEffect.attack(
                Conditions.defendingPlayerHasLess(creatures),
                "you control more creatures than defending player"
        ));
        addStaticEffect(CantAttackOrBlockUnlessEffect.block(
                Conditions.attackingPlayerHasLess(creatures),
                "you control more creatures than attacking player"
        ));
    }
}
