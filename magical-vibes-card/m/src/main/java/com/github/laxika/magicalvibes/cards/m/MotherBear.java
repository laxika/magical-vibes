package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.ActivationTimingRestriction;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;

import java.util.List;

@CardRegistration(set = "MH1", collectorNumber = "171")
public class MotherBear extends Card {

    public MotherBear() {
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{3}{G}{G}",
                List.of(
                        new ExileSelfFromGraveyardCost(),
                        CreateTokenEffect.creature("Bear", 2, 2, CardColor.GREEN, CardSubtype.BEAR).withAmount(2)
                ),
                "{3}{G}{G}, Exile this card from your graveyard: Create two 2/2 green Bear creature "
                        + "tokens. Activate only as a sorcery.",
                ActivationTimingRestriction.SORCERY_SPEED
        ));
    }
}
