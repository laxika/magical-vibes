package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "VOW", collectorNumber = "109")
@CardRegistration(set = "DBL", collectorNumber = "376")
public class DyingToServe extends Card {

    public DyingToServe() {
        addTrigger(Triggers.youDiscardOneOrMoreCards(),
                TriggerOptions.DEFAULT.withLimit(TriggerLimit.ONCE_EACH_TURN),
                CreateTokenEffect.creature("Zombie", 2, 2, CardColor.BLACK, CardSubtype.ZOMBIE).tapped());
    }
}
