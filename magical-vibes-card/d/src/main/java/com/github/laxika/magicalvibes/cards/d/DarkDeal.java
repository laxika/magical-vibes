package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.amount.Max;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.amount.Fixed;

@CardRegistration(set = "FRF", collectorNumber = "66")
@CardRegistration(set = "SLD", collectorNumber = "873")
@CardRegistration(set = "PIO", collectorNumber = "89")
@CardRegistration(set = "TLE", collectorNumber = "161")
public class DarkDeal extends Card {

    public DarkDeal() {
        addSpellEffect(new DiscardHandEffect(Subjects.eachPlayer()));
        addSpellEffect(DrawCardEffect.eachEvaluatedFor(
                new Max(new Fixed(0), new Sum(AmountThisWay.discardedByYou(), new Fixed(-1))), Subjects.eachPlayer()));
    }
}
