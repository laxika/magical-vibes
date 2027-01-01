package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.AttachedBoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "KHM", collectorNumber = "88")
public class DraugrsHelm extends Card {

    public DraugrsHelm() {
        CreateTokenEffect zombieBerserker =
                CreateTokenEffect.creature("Zombie", 2, 2, CardColor.BLACK, CardSubtype.ZOMBIE, CardSubtype.BERSERKER);
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                UnlessPaysEffect.youMayPay("{2}{B}", SequenceEffect.of(zombieBerserker,
                                AttachSourceEquipmentToTargetCreatureEffect.toCreatedPermanent(Subjects.source()))).withPrompt("Pay {2}{B} to create a Zombie Berserker token and attach Draugr's Helm to it?"));
        addStaticEffect(new AttachedBoostEffect(new Fixed(2), new Fixed(2), Subjects.attachedCreature()));
        addStaticEffect(new GrantKeywordEffect(Keyword.MENACE, Subjects.attachedCreature()));
        addActivatedAbility(new EquipActivatedAbility("{4}"));
    }
}
