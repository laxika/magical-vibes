package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenAttachedToTargetEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "WOE", collectorNumber = "108")
@CardRegistration(set = "WOE", collectorNumber = "343")
public class SpitefulHexmage extends Card {

    public SpitefulHexmage() {
        target(TargetFilters.creatureYouControl())
                .addTrigger(Triggers.enters(ObjectRelation.THIS),
                        new CreateTokenAttachedToTargetEffect(cursedRoleToken()));
    }

    private static CreateTokenEffect cursedRoleToken() {
        return CreateTokenEffect.noncreature(CardType.ENCHANTMENT, "Cursed", CardSubtype.AURA, CardSubtype.ROLE)
                .withAbilities(List.of(StaticAbility.of(new SetBasePowerToughnessEffect(1, 1, Subjects.attachedCreature()))));
    }
}
