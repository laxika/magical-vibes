package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsLandPredicate;

import java.util.List;

@CardRegistration(set = "APC", collectorNumber = "104")
@CardRegistration(set = "EMA", collectorNumber = "203")
@CardRegistration(set = "VMA", collectorNumber = "253")
public class GoblinTrenches extends Card {

    public GoblinTrenches() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}",
                List.of(
                        new SacrificePermanentCost(new PermanentIsLandPredicate(), "Sacrifice a land"),
                        CreateTokenEffect.creature("Goblin Soldier", 1, 1, List.of(CardColor.RED, CardColor.WHITE),
                                CardSubtype.GOBLIN, CardSubtype.SOLDIER)
                                .withAmount(2)
                ),
                "{2}, Sacrifice a land: Create two 1/1 red and white Goblin Soldier creature tokens."
        ));
    }
}
