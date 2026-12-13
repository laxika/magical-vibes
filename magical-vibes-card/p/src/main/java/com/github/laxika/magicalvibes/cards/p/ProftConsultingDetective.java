package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FRA", collectorNumber = "218")
public class ProftConsultingDetective extends Card {

    public ProftConsultingDetective() {
        // Whenever you scry or surveil, you may pay {2}. If you do, put a +1/+1 counter on Proft and draw a card.
        addTrigger(List.of(Triggers.youScry(), Triggers.youSurveil()),
                UnlessPaysEffect.youMayPay("{2}", SequenceEffect.of(
                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE),
                        new DrawCardEffect(1))));
    }
}
