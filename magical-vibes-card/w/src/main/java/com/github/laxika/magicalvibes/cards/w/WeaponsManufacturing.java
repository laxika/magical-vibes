package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.TriggeredAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "EOE", collectorNumber = "168")
public class WeaponsManufacturing extends Card {

    public WeaponsManufacturing() {
        addTrigger(Triggers.enters(Triggers.NONTOKEN_ARTIFACT, ObjectRelation.YOU_CONTROL),
                CreateTokenEffect.artifact("Munitions")
                        .withAbilities(List.of(new TriggeredAbility(Triggers.leavesBattlefield(ObjectRelation.THIS),
                                DealDamageEffect.toAnyTarget(2)))));
    }
}
