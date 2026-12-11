package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ChoosePlayerOnEnterEffect;
import com.github.laxika.magicalvibes.model.effect.DoubleDamageBetweenChosenPlayersEffect;

@CardRegistration(set = "C14", collectorNumber = "32")
@CardRegistration(set = "CM2", collectorNumber = "84")
public class BitterFeud extends Card {

    public BitterFeud() {
        addStaticEffect(ChoosePlayerOnEnterEffect.players(2));
        addStaticEffect(new DoubleDamageBetweenChosenPlayersEffect());
    }
}
