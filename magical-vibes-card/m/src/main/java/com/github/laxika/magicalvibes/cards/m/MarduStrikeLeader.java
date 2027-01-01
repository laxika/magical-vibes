package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "FRF", collectorNumber = "75")
public class MarduStrikeLeader extends Card {

    public MarduStrikeLeader() {
        addCastingOption(new AlternateHandCast("{3}{B}"));
        addTrigger(Triggers.attacks(),
                CreateTokenEffect.creature("Warrior", 2, 1, CardColor.BLACK, CardSubtype.WARRIOR));
    }
}
