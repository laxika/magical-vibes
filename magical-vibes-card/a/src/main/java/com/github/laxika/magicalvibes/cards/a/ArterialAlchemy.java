package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.EquipActivatedAbility;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.amount.PlayersInGame;
import com.github.laxika.magicalvibes.model.amount.Sum;
import com.github.laxika.magicalvibes.model.effect.AttachedBoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.GrantEffectEffect;
import com.github.laxika.magicalvibes.model.effect.GrantSubtypeEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsTokenPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicate;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "VOC", collectorNumber = "23")
@CardRegistration(set = "VOC", collectorNumber = "61")
public class ArterialAlchemy extends Card {

    public ArterialAlchemy() {
        // "Blood tokens": tokens with the subtype, not a nontoken copy of one.
        PermanentPredicate blood = new PermanentAllOfPredicate(List.of(
                new PermanentIsTokenPredicate(),
                new PermanentHasSubtypePredicate(CardSubtype.BLOOD)));

        // When this enchantment enters, create a Blood token for each opponent you have.
        addTrigger(Triggers.enters(ObjectRelation.THIS),
                CreateTokenEffect.ofBloodToken(new Sum(new PlayersInGame(), new Fixed(-1))));

        // Blood tokens you control are Equipment in addition to their other types.
        addStaticEffect(new GrantSubtypeEffect(CardSubtype.EQUIPMENT, Subjects.permanentsYouControl(), false, blood));

        // Blood tokens you control have "Equipped creature gets +2/+0".
        addStaticEffect(new GrantEffectEffect(
                        new AttachedBoostEffect(new Fixed(2), new Fixed(0), Subjects.attachedCreature()),
                        Subjects.permanentsYouControl(),
                        blood));

        // ...and equip {2}.
        addStaticEffect(new GrantActivatedAbilityEffect(
                        new EquipActivatedAbility("{2}"), Subjects.permanentsYouControl(), blood));
    }
}
