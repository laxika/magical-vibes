package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.RevealTopCardOfLibraryEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoGraveyardEffect;
import com.github.laxika.magicalvibes.model.effect.GainLifeEffect;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;

@CardRegistration(set = "INV", collectorNumber = "265")
@CardRegistration(set = "VMA", collectorNumber = "259")
@CardRegistration(set = "UMA", collectorNumber = "205")
public class RevivingVapors extends Card {

    public RevivingVapors() {
        addSpellEffect(RevealTopCardOfLibraryEffect.topCards(Subjects.you(), new Fixed(3)));
        addSpellEffect(ChooseCardEffect.oneOf(Subjects.cardsThisWay(StepKind.REVEAL), "one of them")
                .pickingInWholeList("Put one of them into your hand.", "Put one of them into your hand."));
        addSpellEffect(new PutCardsIntoHandEffect(Subjects.cardsThisWay(StepKind.CHOOSE)));
        addSpellEffect(new GainLifeEffect(AmountThisWay.chosenManaValue()));
        addSpellEffect(new PutCardsIntoGraveyardEffect(Subjects.theRest(StepKind.REVEAL)));
    }
}
