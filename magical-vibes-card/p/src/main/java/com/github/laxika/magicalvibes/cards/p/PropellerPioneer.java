package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.model.CounterType;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.condition.NotCondition;
import com.github.laxika.magicalvibes.model.condition.SourceIsOnBattlefield;
import com.github.laxika.magicalvibes.model.effect.ChooseOneAtResolutionEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseOneEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.PutCountersEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "KLD", collectorNumber = "24")
@CardRegistration(set = "KLR", collectorNumber = "26")
public class PropellerPioneer extends Card {

    private static final CreateTokenEffect SERVO = CreateTokenEffect.colorlessCreature("Servo", 1, 1, CardSubtype.SERVO)
            .withTypes(CardType.ARTIFACT);

    public PropellerPioneer() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), new ChooseOneAtResolutionEffect(new ChooseOneEffect(List.of(
                new ChooseOneEffect.ChooseOneOption(
                        "Put a +1/+1 counter on Propeller Pioneer",
                        List.of(
                                new ConditionalEffect(new SourceIsOnBattlefield(),
                                        PutCountersEffect.onSelf(CounterType.PLUS_ONE_PLUS_ONE)),
                                new ConditionalEffect(new NotCondition(new SourceIsOnBattlefield()),
                                        SERVO)
                        )
                ),
                new ChooseOneEffect.ChooseOneOption(
                        "Create a 1/1 colorless Servo artifact creature token",
                        SERVO
                )
        ))));
    }
}
