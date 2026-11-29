package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "USG", collectorNumber = "111")
@CardRegistration(set = "BRB", collectorNumber = "99")
@CardRegistration(set = "IMA", collectorNumber = "77")
@CardRegistration(set = "SLD", collectorNumber = "1775")
@CardRegistration(set = "SLD", collectorNumber = "2182")
@CardRegistration(set = "CMD", collectorNumber = "70")
@CardRegistration(set = "SLZ", collectorNumber = "33")
@CardRegistration(set = "SLZ", collectorNumber = "154")
@CardRegistration(set = "SLZ", collectorNumber = "275")
@CardRegistration(set = "C15", collectorNumber = "111")
@CardRegistration(set = "OTC", collectorNumber = "123")
@CardRegistration(set = "LCC", collectorNumber = "180")
@CardRegistration(set = "C20", collectorNumber = "128")
@CardRegistration(set = "C16", collectorNumber = "104")
@CardRegistration(set = "KHC", collectorNumber = "46")
@CardRegistration(set = "CM2", collectorNumber = "55")
public class Windfall extends Card {

    public Windfall() {
        addSpellEffect(new DiscardHandEffect(Subjects.eachPlayer()));
        addSpellEffect(new DrawCardEffect(AmountThisWay.greatestDiscardedByAPlayer(), Subjects.eachPlayer()));
    }
}
