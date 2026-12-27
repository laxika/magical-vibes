package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.Scaled;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.DrawUpToNCardsEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "5ED", collectorNumber = "65")
@CardRegistration(set = "HML", collectorNumber = "20")
public class Truce extends Card {

    public Truce() {
        // Each player may draw up to two cards. For each card less than two a player draws this way, that player
        // gains 2 life.
        addSpellEffect(new DrawUpToNCardsEffect(2, Subjects.eachPlayer()));
        addSpellEffect(new GainLifeEffect(
                new Sum(new Fixed(4), new Scaled(AmountThisWay.cardsYouDrew(), -2)), Subjects.eachPlayer()));
    }
}
