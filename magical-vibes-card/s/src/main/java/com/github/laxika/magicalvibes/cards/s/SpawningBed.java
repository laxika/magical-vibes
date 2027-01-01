package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.AwardManaEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;

import java.util.List;

@CardRegistration(set = "PIO", collectorNumber = "277")
@CardRegistration(set = "BFZ", collectorNumber = "248")
public class SpawningBed extends Card {

    private static final CreateTokenEffect ELDRAZI_SCION =
            CreateTokenEffect.colorlessCreature("Eldrazi Scion", 1, 1, CardSubtype.ELDRAZI, CardSubtype.SCION)
                    .withAmount(3)
                    .withActivatedAbilities(List.of(new ActivatedAbility(
                    false,
                    null,
                    List.of(new SacrificeSelfCost(), new AwardManaEffect(ManaColor.COLORLESS)),
                    "Sacrifice this token: Add {C}."
            )));

    public SpawningBed() {
        // {T}: Add {C}.
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.COLORLESS));

        // {6}, {T}, Sacrifice this land: Create three 1/1 colorless Eldrazi Scion creature
        // tokens. They have "Sacrifice this token: Add {C}."
        addActivatedAbility(new ActivatedAbility(
                true,
                "{6}",
                List.of(new SacrificeSelfCost(), ELDRAZI_SCION),
                "{6}, {T}, Sacrifice this land: Create three 1/1 colorless Eldrazi Scion creature "
                        + "tokens. They have \"Sacrifice this token: Add {C}.\""
        ));
    }
}
