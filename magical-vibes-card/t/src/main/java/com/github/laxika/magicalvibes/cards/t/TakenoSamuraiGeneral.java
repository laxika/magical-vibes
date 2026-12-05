package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.SourceCharacteristicCount;
import com.github.laxika.magicalvibes.model.effect.BushidoEffect;
import com.github.laxika.magicalvibes.model.effect.DynamicStaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "CHK", collectorNumber = "46")
public class TakenoSamuraiGeneral extends Card {

    public TakenoSamuraiGeneral() {
        addTrigger(Triggers.blocks(), TriggerOptions.ONE_OR_MORE, new BushidoEffect(2));
        addTrigger(Triggers.becomesBlocked(), new BushidoEffect(2));
        // Each other Samurai creature you control gets +1/+1 for each point of bushido it has.
        addStaticEffect(new DynamicStaticBoostEffect(SourceCharacteristicCount.bushido(),
                SourceCharacteristicCount.bushido(), Subjects.otherCreaturesYouControl(),
                new PermanentHasSubtypePredicate(CardSubtype.SAMURAI), true));
    }
}
