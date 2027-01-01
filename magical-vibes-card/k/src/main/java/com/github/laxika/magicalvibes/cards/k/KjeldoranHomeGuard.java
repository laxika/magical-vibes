package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.condition.SourceAttackedOrBlockedThisCombat;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "ALL", collectorNumber = "8")
@CardRegistration(set = "CST", collectorNumber = "3")
@CardRegistration(set = "CST", collectorNumber = "8")
@CardRegistration(set = "ME2", collectorNumber = "22")
public class KjeldoranHomeGuard extends Card {

    private static final CreateTokenEffect DESERTER_TOKEN =
            CreateTokenEffect.creature("Deserter", 0, 1, CardColor.WHITE, CardSubtype.DESERTER);

    public KjeldoranHomeGuard() {
        // At end of combat, if this creature attacked or blocked this combat, put a -0/-1 counter on
        // this creature and create a 0/1 white Deserter creature token.
        addTrigger(Triggers.endOfCombat(),
                TriggerOptions.DEFAULT.withInterveningIf(new SourceAttackedOrBlockedThisCombat()),
                PutCountersEffect.onSelf(CounterType.MINUS_ZERO_MINUS_ONE),
                DESERTER_TOKEN);
    }
}
