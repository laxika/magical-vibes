package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardCardTypeCost;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "FUT", collectorNumber = "22")
public class GoldmeadowLookout extends Card {

    public GoldmeadowLookout() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{W}",
                List.of(
                        new DiscardCardTypeCost(null, null),
                        CreateTokenEffect.creature("Goldmeadow Harrier", 1, 1, CardColor.WHITE,
                                CardSubtype.KITHKIN, CardSubtype.SOLDIER)
                                .withActivatedAbilities(List.of(new ActivatedAbility(
                                        true,
                                        "{W}",
                                        List.of(new TapPermanentsEffect(Subjects.target())),
                                        "{W}, {T}: Tap target creature.",
                                        TargetFilters.creature()
                                )))
                ),
                "{W}, {T}, Discard a card: Create a 1/1 white Kithkin Soldier creature token named Goldmeadow Harrier. It has \"{W}, {T}: Tap target creature.\""
        ));
    }
}
