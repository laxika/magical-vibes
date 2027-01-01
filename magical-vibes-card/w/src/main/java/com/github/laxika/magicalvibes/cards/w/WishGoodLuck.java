package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.AnimatePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CrewCost;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;

import java.util.List;

@CardRegistration(set = "YDFT", collectorNumber = "28")
public class WishGoodLuck extends Card {

    public WishGoodLuck() {
        addSpellEffect(foodToken());
        addSpellEffect(CreateTokenEffect.ofTreasureToken(1).tapped());
        addSpellEffect(vehicleToken());
    }

    private static CreateTokenEffect foodToken() {
        return CreateTokenEffect.artifact("Food", CardSubtype.FOOD)
                .withActivatedAbilities(List.of(
                new ActivatedAbility(
                        true,
                        "{2}",
                        List.of(new SacrificeSelfCost(), new GainLifeEffect(3)),
                        "{2}, {T}, Sacrifice this token: You gain 3 life."
                )));
    }

    private static CreateTokenEffect vehicleToken() {
        return CreateTokenEffect.artifact("Vehicle", CardSubtype.VEHICLE).withPowerToughness(3, 2)
                .withActivatedAbilities(List.of(new ActivatedAbility(
                        false,
                        null,
                        List.of(new CrewCost(1), AnimatePermanentsEffect.crew()),
                        "Crew 1"
                )));
    }
}
