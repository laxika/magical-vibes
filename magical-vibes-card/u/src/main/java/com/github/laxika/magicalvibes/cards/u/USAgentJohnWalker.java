package com.github.laxika.magicalvibes.cards.u;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "MSH", collectorNumber = "236")
public class USAgentJohnWalker extends Card {

    public USAgentJohnWalker() {
        CreateTokenEffect sturdyShield = CreateTokenEffect.artifact("Sturdy Shield", CardSubtype.EQUIPMENT)
                .withAbilities(List.of(StaticAbility.of(new StaticBoostEffect(1, 2, Subjects.attachedCreature()))))
                .withActivatedAbilities(List.of(new EquipActivatedAbility("{2}")));
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                sturdyShield, new AttachSourceEquipmentToTargetCreatureEffect(Subjects.createdThisResolution(), Subjects.source()));
    }
}
