package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ExileGraveyardCardsEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.AllowCastFromCardsExiledWithSourceEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "C17", collectorNumber = "17")
public class KheruMindEater extends Card {

    public KheruMindEater() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                ChooseCardEffect.exactly(Subjects.cardsInHands(Subjects.triggeringPlayer(), null), 1, "a card to exile from your hand")
                        .by(Subjects.triggeringPlayer()),
                ExileGraveyardCardsEffect.cardsWithSource(Subjects.cardsThisWay(StepKind.CHOOSE)).exiledFaceDown());
        addStaticEffect(new AllowCastFromCardsExiledWithSourceEffect(false));
    }
}
