package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.AlternateHandCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;

@CardRegistration(set = "DTK", collectorNumber = "157")
public class SprintingWarbrute extends Card {

    public SprintingWarbrute() {
        addCastingOption(new AlternateHandCast("{3}{R}"));
        addStaticEffect(new MustAttackEffect());
    }
}
