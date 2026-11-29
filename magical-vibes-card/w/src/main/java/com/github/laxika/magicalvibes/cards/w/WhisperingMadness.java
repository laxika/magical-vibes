package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.CipherEncodeEffect;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "GTC", collectorNumber = "207")
@CardRegistration(set = "C16", collectorNumber = "229")
public class WhisperingMadness extends Card {

    public WhisperingMadness() {
        addSpellEffect(new DiscardHandEffect(Subjects.eachPlayer()));
        addSpellEffect(new DrawCardEffect(AmountThisWay.greatestDiscardedByAPlayer(), Subjects.eachPlayer()));
        addSpellEffect(new MayEffect(new CipherEncodeEffect(), "Encode this spell on a creature you control?"));
    }
}
