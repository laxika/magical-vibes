package com.github.laxika.magicalvibes.cards.i;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Ability;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "HOB", collectorNumber = "16")
public class IronHillsBlacksmith extends Card {

    public IronHillsBlacksmith() {
        List<Ability> axeEffects = List.of(StaticAbility.of(new StaticBoostEffect(1, 0, Subjects.attachedCreature())));
        CreateTokenEffect axeToken = CreateTokenEffect.artifact("Axe", CardSubtype.EQUIPMENT).withAbilities(axeEffects)
                .withActivatedAbilities(List.of(new EquipActivatedAbility("{2}")));
        addTrigger(Triggers.enters(ObjectRelation.THIS), axeToken);
    }
}
