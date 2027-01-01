package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "FIN", collectorNumber = "179")
public class ChocoboRacetrack extends Card {

    public ChocoboRacetrack() {
        CreateTokenEffect bird = CreateTokenEffect.creature("Bird", 2, 2, CardColor.GREEN, CardSubtype.BIRD)
                .withAbilities(List.of(new TriggeredAbility(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL),
                        BoostEffect.self(1, 0))));
        addTrigger(Triggers.enters(Triggers.LAND, ObjectRelation.YOU_CONTROL), bird);
    }
}
