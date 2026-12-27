package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ODY", collectorNumber = "66")
public class BalshanBeguiler extends Card {

    public BalshanBeguiler() {
        addTrigger(Triggers.dealsCombatDamageToPlayer(),
                RevealTopCardOfLibraryEffect.topCards(Subjects.triggeringPlayer(), new Fixed(2)),
                ChooseCardEffect.announced(Subjects.cardsThisWay(StepKind.REVEAL), "one of those cards")
                        .pickingInSearchWindow("Choose 1 of these cards to put into that player's graveyard. "
                                + "The rest will be put on top of the library in any order."),
                new PutCardsIntoGraveyardEffect(Subjects.cardsThisWay(StepKind.CHOOSE)),
                PutCardsIntoLibraryEffect.onTop(Subjects.theRest(StepKind.REVEAL)).arrangedBy(Subjects.you()));
    }
}
