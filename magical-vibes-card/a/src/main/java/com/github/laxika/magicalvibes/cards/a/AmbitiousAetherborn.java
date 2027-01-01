package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "KLD", collectorNumber = "72")
public class AmbitiousAetherborn extends Card {

    public AmbitiousAetherborn() {
        CreateTokenEffect servo = CreateTokenEffect.colorlessCreature("Servo", 1, 1, CardSubtype.SERVO)
                .withTypes(CardType.ARTIFACT);
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new com.github.laxika.magicalvibes.model.effect.ConditionalReplacementEffect(
                new com.github.laxika.magicalvibes.model.condition.SourceCardOnBattlefield(), servo,
                new com.github.laxika.magicalvibes.model.effect.MayEffect(PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE),
                        "Put a +1/+1 counter on Ambitious Aetherborn?", servo)));
    }
}
