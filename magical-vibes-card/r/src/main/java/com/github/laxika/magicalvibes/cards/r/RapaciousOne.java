package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ROE", collectorNumber = "162")
@CardRegistration(set = "CMD", collectorNumber = "133")
@CardRegistration(set = "CMM", collectorNumber = "249")
public class RapaciousOne extends Card {

    private static final CreateTokenEffect SPAWN_TOKEN =
            CreateTokenEffect.colorlessCreature("Eldrazi Spawn", 0, 1, CardSubtype.ELDRAZI, CardSubtype.SPAWN)
                    .withAmount(new EventValue())
                    .withActivatedAbilities(List.of(new ActivatedAbility(
                    false,
                    null,
                    List.of(new SacrificeSelfCost(), new AwardManaEffect(ManaColor.COLORLESS)),
                    "Sacrifice this token: Add {C}."
            )));

    public RapaciousOne() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(), SPAWN_TOKEN);
    }
}
