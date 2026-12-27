package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.effect.ChooseCardEffect;
import com.github.laxika.magicalvibes.model.effect.ExileCardsEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "NCC", collectorNumber = "72")
@CardRegistration(set = "NCC", collectorNumber = "172")
public class GrimeGorger extends Card {

    public GrimeGorger() {
        addTrigger(Triggers.attacks(),
                ChooseCardEffect.upTo(Subjects.cardsInGraveyards(Subjects.defendingPlayer(), null),
                                CardType.values().length,
                                "one card of each card type from defending player's graveyard to exile")
                        .withDifferentCardTypes(),
                ExileCardsEffect.cards(Subjects.cardsThisWay(StepKind.CHOOSE)),
                PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE, new AmountThisWay(StepKind.EXILE)));
    }
}
