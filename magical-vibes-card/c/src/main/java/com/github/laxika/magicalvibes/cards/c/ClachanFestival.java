package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ECL", collectorNumber = "10")
public class ClachanFestival extends Card {

    public ClachanFestival() {
        // When this enchantment enters, create two 1/1 green and white Kithkin creature tokens.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.creature("Kithkin", 1, 1, List.of(CardColor.WHITE, CardColor.GREEN),
                        CardSubtype.KITHKIN)
                        .withAmount(2));

        // {4}{W}: Create a 1/1 green and white Kithkin creature token.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{4}{W}",
                List.of(CreateTokenEffect.creature("Kithkin", 1, 1, List.of(CardColor.WHITE, CardColor.GREEN),
                        CardSubtype.KITHKIN)),
                "{4}{W}: Create a 1/1 green and white Kithkin creature token."
        ));
    }
}
