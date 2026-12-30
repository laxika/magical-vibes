package com.github.laxika.magicalvibes.cards.l;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardIsHistoricPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "ACR", collectorNumber = "7")
@CardRegistration(set = "ACR", collectorNumber = "127")
public class LaylaHassan extends Card {

    public LaylaHassan() {
        PutCardsIntoHandEffect returnHistoricCard = PutCardsIntoHandEffect.targetFromYourGraveyard(
                new CardIsHistoricPredicate());

        addTrigger(Triggers.enters(ObjectRelation.THIS), returnHistoricCard);
        addTrigger(Triggers.creaturesYouControlDealCombatDamageToPlayer()
                        .withFilter(new PermanentHasSubtypePredicate(CardSubtype.ASSASSIN)),
                returnHistoricCard);
    }
}
