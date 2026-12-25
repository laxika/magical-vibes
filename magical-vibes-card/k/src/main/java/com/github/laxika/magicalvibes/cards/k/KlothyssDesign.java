package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.amount.Devotion;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;

@CardRegistration(set = "THB", collectorNumber = "176")
public class KlothyssDesign extends Card {

    public KlothyssDesign() {
        Devotion greenDevotion = new Devotion(ManaColor.GREEN);
        addSpellEffect(BoostEffect.creaturesYouControl(greenDevotion, greenDevotion));
    }
}
