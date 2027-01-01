package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.GraveyardCast;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsFromGraveyardCost;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "DMU", collectorNumber = "146")
@CardRegistration(set = "DMU", collectorNumber = "291")
public class SqueeDubiousMonarch extends Card {

    public SqueeDubiousMonarch() {
        addTrigger(Triggers.attacks(), CreateTokenEffect.creature("Goblin", 1, 1, CardColor.RED, CardSubtype.GOBLIN)
                .tappedAndAttacking());

        addCastingOption(new GraveyardCast(null, "{3}{R}", List.of(
                new ExileCardsFromGraveyardCost(4, null))));
    }
}
