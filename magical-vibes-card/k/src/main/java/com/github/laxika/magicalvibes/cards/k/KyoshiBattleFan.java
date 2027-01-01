package com.github.laxika.magicalvibes.cards.k;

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


@CardRegistration(set = "TLA", collectorNumber = "257")
public class KyoshiBattleFan extends Card {

    public KyoshiBattleFan() {
        addTrigger(Triggers.enters(ObjectRelation.THIS), SequenceEffect.of(
                CreateTokenEffect.creature("Ally", 1, 1, CardColor.WHITE, CardSubtype.ALLY),
                AttachSourceEquipmentToTargetCreatureEffect.toCreatedPermanent(Subjects.source())));
        addStaticEffect(new StaticBoostEffect(1, 0, Subjects.attachedCreature()));
        addActivatedAbility(new EquipActivatedAbility("{2}"));
    }
}
