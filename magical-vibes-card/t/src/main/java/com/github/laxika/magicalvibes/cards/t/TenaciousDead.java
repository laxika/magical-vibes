package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "M14", collectorNumber = "118")
public class TenaciousDead extends Card {

    public TenaciousDead() {
        // When this creature dies, you may pay {1}{B}. If you do, return it to the battlefield
        // tapped under its owner's control.
        addTrigger(Triggers.dies(ObjectRelation.THIS), UnlessPaysEffect.youMayPay("{1}{B}",
                new PutCardsOntoBattlefieldEffect(Subjects.sourceObjectCard()).enteringTapped())
                        .withPrompt("Pay {1}{B} to return Tenacious Dead to the battlefield tapped?"));
    }
}
