package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "M11", collectorNumber = "25")
@CardRegistration(set = "M12", collectorNumber = "32")
@CardRegistration(set = "C19", collectorNumber = "73")
public class RocEgg extends Card {

    public RocEgg() {
        // When Roc Egg dies, create a 3/3 white Bird creature token with flying.
        addTrigger(Triggers.dies(ObjectRelation.THIS),
                CreateTokenEffect.creature("Bird", 3, 3, CardColor.WHITE, CardSubtype.BIRD)
                        .withKeywords(Keyword.FLYING));
    }
}
