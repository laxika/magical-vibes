package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;

import java.util.List;

@CardRegistration(set = "ROE", collectorNumber = "10")
@CardRegistration(set = "M3C", collectorNumber = "159")
public class SkitteringInvasion extends Card {

    public SkitteringInvasion() {
        addSpellEffect(
                CreateTokenEffect.colorlessCreature("Eldrazi Spawn", 0, 1, CardSubtype.ELDRAZI, CardSubtype.SPAWN)
                        .withAmount(5)
                        .withActivatedAbilities(List.of(new ActivatedAbility(
                        false,
                        null,
                        List.of(new SacrificeSelfCost(), new AwardManaEffect(ManaColor.COLORLESS)),
                        "Sacrifice this token: Add {C}."
                ))));
    }
}
