package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.ExileSelfCost;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ELD", collectorNumber = "223")
public class InquisitivePuppet extends Card {

    public InquisitivePuppet() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new ScryEffect(1));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new ExileSelfCost(),
                        CreateTokenEffect.creature("Human", 1, 1, CardColor.WHITE, CardSubtype.HUMAN)
                ),
                "Exile this creature: Create a 1/1 white Human creature token."
        ));
    }
}
