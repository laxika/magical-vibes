package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DiscardHandEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;

@CardRegistration(set = "RNA", collectorNumber = "61")
public class AwakenTheErstwhile extends Card {

    public AwakenTheErstwhile() {
        addSpellEffect(new DiscardHandEffect(Subjects.eachPlayer()));
        addSpellEffect(CreateTokenEffect.blackZombie(1)
                .withAmount(AmountThisWay.discardedByYou())
                .forController(Subjects.eachPlayer()));
    }
}
