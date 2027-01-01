package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;

import java.util.List;

@CardRegistration(set = "FUT", collectorNumber = "163")
@CardRegistration(set = "TSR", collectorNumber = "273")
public class Sliversmith extends Card {

    public Sliversmith() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{1}",
                List.of(
                        new DiscardCardTypeCost(null, null),
                        CreateTokenEffect.colorlessCreature("Metallic Sliver", 1, 1, CardSubtype.SLIVER)
                                .withTypes(CardType.ARTIFACT)
                ),
                "{1}, {T}, Discard a card: Create a 1/1 colorless Sliver artifact creature token named Metallic Sliver."
        ));
    }
}
