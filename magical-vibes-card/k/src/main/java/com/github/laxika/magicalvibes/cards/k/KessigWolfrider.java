package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;

import java.util.List;

@CardRegistration(set = "VOW", collectorNumber = "165")
@CardRegistration(set = "DBL", collectorNumber = "432")
public class KessigWolfrider extends Card {

    public KessigWolfrider() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}{R}",
                List.of(
                        new ExileCardsFromGraveyardCost(3, null),
                        CreateTokenEffect.creature("Wolf", 3, 2, CardColor.RED, CardSubtype.WOLF)
                ),
                "{2}{R}, {T}, Exile three cards from your graveyard: Create a 3/2 red Wolf creature token."
        ));
    }
}
