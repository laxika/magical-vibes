package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AbilityZones;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfFromGraveyardCost;

import java.util.List;

@CardRegistration(set = "STX", collectorNumber = "109")
public class IllustriousHistorian extends Card {

    public IllustriousHistorian() {
        // {5}, Exile this card from your graveyard: Create a tapped 3/2 red and white Spirit creature token.
        addActivatedAbility(AbilityZones.GRAVEYARD, new ActivatedAbility(
                false,
                "{5}",
                List.of(
                        new ExileSelfFromGraveyardCost(),
                        CreateTokenEffect.creature("Spirit", 3, 2, List.of(CardColor.RED, CardColor.WHITE),
                                CardSubtype.SPIRIT)
                                .tapped()
                ),
                "{5}, Exile this card from your graveyard: Create a tapped 3/2 red and white Spirit creature token."
        ));
    }
}
