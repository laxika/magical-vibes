package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.FlashSurchargeCast;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokensAttachedToControlledCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.SetBasePowerToughnessEffect;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

@CardRegistration(set = "WOE", collectorNumber = "42")
@CardRegistration(set = "WOE", collectorNumber = "330")
public class AsinineAntics extends Card {

    public AsinineAntics() {
        addCastingOption(new FlashSurchargeCast(2));
        addSpellEffect(new CreateTokensAttachedToControlledCreaturesEffect(
                cursedRoleToken(), new PermanentIsCreaturePredicate(), Subjects.eachOpponent()));
    }

    private static CreateTokenEffect cursedRoleToken() {
        return CreateTokenEffect.noncreature(CardType.ENCHANTMENT, "Cursed", CardSubtype.AURA, CardSubtype.ROLE)
                .withAbilities(List.of(StaticAbility.of(new SetBasePowerToughnessEffect(1, 1, Subjects.attachedCreature()))));
    }
}
