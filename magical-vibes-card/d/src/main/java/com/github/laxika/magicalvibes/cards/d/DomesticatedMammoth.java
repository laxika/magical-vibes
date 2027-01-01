package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.effect.EnterWithTokenAttachedEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.EnchantedCreatureCantAttackOrBlockEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "MB1", collectorNumber = "72")
public class DomesticatedMammoth extends Card {

    public DomesticatedMammoth() {
        addStaticEffect(new EnterWithTokenAttachedEffect(pacifismToken(), "{1}{W}"));
    }

    private static CreateTokenEffect pacifismToken() {
        return CreateTokenEffect.noncreature(CardType.ENCHANTMENT, "Pacifism", List.of(CardColor.WHITE),
                CardSubtype.AURA)
                .withAbilities(List.of(StaticAbility.of(new EnchantedCreatureCantAttackOrBlockEffect())))
                .enchanting(TargetFilters.creature());
    }
}
