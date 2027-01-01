package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ROE", collectorNumber = "193")
@CardRegistration(set = "MM2", collectorNumber = "147")
@CardRegistration(set = "MB1", collectorNumber = "147")
@CardRegistration(set = "2XM", collectorNumber = "173")
@CardRegistration(set = "CMM", collectorNumber = "301")
public class KozileksPredator extends Card {

    public KozileksPredator() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.colorlessCreature("Eldrazi Spawn", 0, 1, CardSubtype.ELDRAZI, CardSubtype.SPAWN)
                        .withAmount(2)
                        .withActivatedAbilities(List.of(new ActivatedAbility(
                        false,
                        null,
                        List.of(new SacrificeSelfCost(), new AwardManaEffect(ManaColor.COLORLESS)),
                        "Sacrifice this token: Add {C}."
                ))));
    }
}
