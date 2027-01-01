package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "HOB", collectorNumber = "10")
public class DwarvenShortsword extends Card {

    public DwarvenShortsword() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                CreateTokenEffect.creature("Dwarf", 2, 2, CardColor.RED, CardSubtype.DWARF),
                AttachSourceEquipmentToTargetCreatureEffect.toCreatedPermanent(Subjects.source())));
        addStaticEffect(new StaticBoostEffect(1, 2, Subjects.attachedCreature()));
        addActivatedAbility(new EquipActivatedAbility("{2}"));
    }
}
