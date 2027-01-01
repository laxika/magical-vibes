package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "GRN", collectorNumber = "168")
@CardRegistration(set = "SCD", collectorNumber = "2")
public class EmmaraSoulOfTheAccord extends Card {

    public EmmaraSoulOfTheAccord() {
        addTrigger(Triggers.becomesTapped(),
                CreateTokenEffect.creature("Soldier", 1, 1, CardColor.WHITE, CardSubtype.SOLDIER)
                        .withKeywords(Keyword.LIFELINK));
    }
}
