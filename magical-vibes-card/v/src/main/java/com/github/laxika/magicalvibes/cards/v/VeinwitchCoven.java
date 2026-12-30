package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.PutCardsIntoHandEffect;
import com.github.laxika.magicalvibes.model.filter.CardTypePredicate;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "SOC", collectorNumber = "228")
@CardRegistration(set = "C21", collectorNumber = "46")
@CardRegistration(set = "OTC", collectorNumber = "151")
public class VeinwitchCoven extends Card {

    public VeinwitchCoven() {
        // Whenever you gain life, you may pay {B}. If you do, return target creature card from your
        // graveyard to your hand.
        addTrigger(Triggers.youGainLife(), UnlessPaysEffect.youMayPay("{B}",
                PutCardsIntoHandEffect.targetFromYourGraveyard(new CardTypePredicate(CardType.CREATURE)))
                        .withPrompt("Pay {B} to return target creature card from your graveyard to your hand?"));
    }
}
