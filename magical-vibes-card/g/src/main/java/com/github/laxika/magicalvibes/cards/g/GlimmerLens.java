package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.LivingWeaponEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "ONC", collectorNumber = "6")
@CardRegistration(set = "ONC", collectorNumber = "44")
public class GlimmerLens extends Card {

    public GlimmerLens() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new LivingWeaponEffect(CreateTokenEffect.creature("Rebel", 2, 2, CardColor.RED, CardSubtype.REBEL)));
        addTrigger(Triggers.attacks(),
                TriggerOptions.DEFAULT.withEventCondition(
                        Conditions.attackedWithAtLeast(2, new PermanentIsCreaturePredicate())),
                new DrawCardEffect());
        addActivatedAbility(new EquipActivatedAbility("{1}{W}"));
    }
}
