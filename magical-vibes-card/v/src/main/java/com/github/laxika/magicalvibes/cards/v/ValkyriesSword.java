package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.AttachSourceEquipmentToTargetCreatureEffect;
import com.github.laxika.magicalvibes.model.effect.AttachedBoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;


@CardRegistration(set = "KHM", collectorNumber = "36")
public class ValkyriesSword extends Card {

    public ValkyriesSword() {
        CreateTokenEffect angel =
                CreateTokenEffect.creature("Angel Warrior", 4, 4, CardColor.WHITE,
                        CardSubtype.ANGEL, CardSubtype.WARRIOR)
                        .withKeywords(Keyword.FLYING, Keyword.VIGILANCE);
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                UnlessPaysEffect.youMayPay("{4}{W}", SequenceEffect.of(angel,
                                AttachSourceEquipmentToTargetCreatureEffect.toCreatedPermanent(Subjects.source()))).withPrompt("Pay {4}{W} to create an Angel Warrior token and attach Valkyrie's Sword to it?"));
        addStaticEffect(new AttachedBoostEffect(new Fixed(2), new Fixed(1), Subjects.attachedCreature()));
        addActivatedAbility(new EquipActivatedAbility("{3}"));
    }
}
