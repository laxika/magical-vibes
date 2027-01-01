package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.model.amount.EventValue;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateXTokenWithXCountersEffect;
import com.github.laxika.magicalvibes.model.effect.TransformSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MOM", collectorNumber = "139")
public class FurnaceGremlin extends Card {

    public FurnaceGremlin() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{R}",
                List.of(BoostEffect.self(1, 0)),
                "{1}{R}: This creature gets +1/+0 until end of turn."
        ));

        addTrigger(Triggers.dies(ObjectRelation.THIS), new CreateXTokenWithXCountersEffect(
                incubatorToken(), new EventValue(), CounterType.PLUS_ONE_PLUS_ONE, true));
    }

    private static CreateTokenEffect incubatorToken() {
        ActivatedAbility transform = new ActivatedAbility(
                false,
                "{2}",
                List.of(new TransformSelfEffect()),
                "{2}: Transform this token."
        );
        return CreateTokenEffect.artifact("Incubator").withActivatedAbilities(List.of(transform));
    }
}
