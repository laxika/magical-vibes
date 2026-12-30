package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "CON", collectorNumber = "100")
@CardRegistration(set = "C13", collectorNumber = "180")
@CardRegistration(set = "C18", collectorNumber = "171")
public class CharnelhoardWurm extends Card {

    public CharnelhoardWurm() {
        addTrigger(Triggers.dealsDamageToOpponent(), new MayEffect(PutCardsIntoHandEffect.targetFromYourGraveyard(
                null), "Return the targeted card to your hand?"));
    }
}
