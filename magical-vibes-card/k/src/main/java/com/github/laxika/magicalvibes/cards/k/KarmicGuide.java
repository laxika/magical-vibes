package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.EchoEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ULG", collectorNumber = "11")
@CardRegistration(set = "EMA", collectorNumber = "17")
@CardRegistration(set = "VMA", collectorNumber = "32")
@CardRegistration(set = "SOC", collectorNumber = "151")
@CardRegistration(set = "SLD", collectorNumber = "281")
@CardRegistration(set = "SLD", collectorNumber = "1911")
@CardRegistration(set = "C13", collectorNumber = "14")
@CardRegistration(set = "MH2", collectorNumber = "263")
@CardRegistration(set = "AFC", collectorNumber = "68")
@CardRegistration(set = "VOC", collectorNumber = "90")
@CardRegistration(set = "CMA", collectorNumber = "13")
public class KarmicGuide extends Card {

    public KarmicGuide() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), PutCardsOntoBattlefieldEffect.targetFromYourGraveyard(
                new CardTypePredicate(CardType.CREATURE)));
        addStaticEffect(new EchoEffect("{3}{W}{W}"));
    }
}
