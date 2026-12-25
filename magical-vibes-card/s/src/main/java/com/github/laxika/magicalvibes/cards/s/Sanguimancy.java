package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.DeterminedOnce;
import com.github.laxika.magicalvibes.model.amount.Devotion;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.LoseLifeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "BNG", collectorNumber = "81")
public class Sanguimancy extends Card {

    public Sanguimancy() {
        DeterminedOnce blackDevotion = new DeterminedOnce(new Devotion(ManaColor.BLACK));
        addSpellEffect(new DrawCardEffect(blackDevotion));
        addSpellEffect(new LoseLifeEffect(blackDevotion, Subjects.you()));
    }
}
