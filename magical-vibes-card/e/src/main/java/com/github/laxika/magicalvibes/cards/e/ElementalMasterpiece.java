package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

import java.util.List;

@CardRegistration(set = "STX", collectorNumber = "182")
public class ElementalMasterpiece extends Card {

    public ElementalMasterpiece() {
        addSpellEffect(
                CreateTokenEffect.creature("Elemental", 4, 4, List.of(CardColor.BLUE, CardColor.RED),
                        CardSubtype.ELEMENTAL)
                        .withAmount(2));
        addActivatedAbility(AbilityZones.HAND, new ActivatedAbility(
                false,
                "{U/R}{U/R}",
                List.of(CreateTokenEffect.ofTreasureToken(1)),
                "{U/R}{U/R}, Discard this card: Create a Treasure token."));
    }
}
