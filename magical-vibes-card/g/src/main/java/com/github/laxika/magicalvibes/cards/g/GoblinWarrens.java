package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;

import java.util.List;

@CardRegistration(set = "6ED", collectorNumber = "187")
@CardRegistration(set = "5ED", collectorNumber = "238")
@CardRegistration(set = "ATH", collectorNumber = "42")
@CardRegistration(set = "FEM", collectorNumber = "59")
@CardRegistration(set = "FEM", collectorNumber = "187")
@CardRegistration(set = "ME4", collectorNumber = "123")
public class GoblinWarrens extends Card {

    public GoblinWarrens() {
        // {2}{R}, Sacrifice two Goblins: Create three 1/1 red Goblin creature tokens.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{R}",
                List.of(
                        SacrificePermanentCost.of(2, new PermanentHasSubtypePredicate(CardSubtype.GOBLIN)),
                        CreateTokenEffect.creature("Goblin", 1, 1, CardColor.RED, CardSubtype.GOBLIN).withAmount(3)
                ),
                "{2}{R}, Sacrifice two Goblins: Create three 1/1 red Goblin creature tokens."
        ));
    }
}
