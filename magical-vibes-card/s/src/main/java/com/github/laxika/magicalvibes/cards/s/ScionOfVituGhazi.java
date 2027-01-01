package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.Zone;
import com.github.laxika.magicalvibes.model.condition.CastFromZone;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PopulateEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "DGM", collectorNumber = "7")
public class ScionOfVituGhazi extends Card {

    public ScionOfVituGhazi() {
        // When this creature enters, if you cast it from your hand, create a 1/1 white Bird
        // creature token with flying, then populate.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                TriggerOptions.DEFAULT.withInterveningIf(new CastFromZone(Zone.HAND)),
                CreateTokenEffect.creature("Bird", 1, 1, CardColor.WHITE, CardSubtype.BIRD)
                        .withKeywords(Keyword.FLYING),
                new PopulateEffect());
    }
}
