package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.LivingWeaponEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "MH2", collectorNumber = "5")
public class BarbedSpike extends Card {

    public BarbedSpike() {
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                new LivingWeaponEffect(CreateTokenEffect.colorlessCreature("Thopter", 1, 1, CardSubtype.THOPTER)
                        .withTypes(CardType.ARTIFACT).withKeywords(Keyword.FLYING)));
        addStaticEffect(new StaticBoostEffect(1, 0, Subjects.attachedCreature()));
        addActivatedAbility(new EquipActivatedAbility("{2}"));
    }
}
