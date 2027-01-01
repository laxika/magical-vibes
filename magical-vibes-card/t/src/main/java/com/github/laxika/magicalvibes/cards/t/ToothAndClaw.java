package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificePermanentCost;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "TMP", collectorNumber = "210")
@CardRegistration(set = "EMA", collectorNumber = "151")
@CardRegistration(set = "C13", collectorNumber = "127")
public class ToothAndClaw extends Card {

    public ToothAndClaw() {
        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        SacrificePermanentCost.of(2, new PermanentIsCreaturePredicate()),
                        CreateTokenEffect.creature("Carnivore", 3, 1, CardColor.RED, CardSubtype.BEAST)
                ),
                "Sacrifice two creatures: Create a 3/1 red Beast creature token named Carnivore."
        ));
    }
}
