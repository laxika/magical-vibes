package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "5DN", collectorNumber = "83")
@CardRegistration(set = "AA4", collectorNumber = "21")
public class BringerOfTheGreenDawn extends Card {

    public BringerOfTheGreenDawn() {
        // You may pay {W}{U}{B}{R}{G} rather than pay this spell's mana cost.
        addCastingOption(new AlternateHandCast("{W}{U}{B}{R}{G}"));

        // At the beginning of your upkeep, you may create a 3/3 green Beast creature token.
        addTrigger(Triggers.upkeep(ActivePlayer.YOU), new MayEffect(
                CreateTokenEffect.creature("Beast", 3, 3, CardColor.GREEN, CardSubtype.BEAST),
                "Create a 3/3 green Beast creature token?"
        ));
    }
}
