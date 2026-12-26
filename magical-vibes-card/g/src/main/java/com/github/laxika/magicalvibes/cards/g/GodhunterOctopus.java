package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.AnyOf;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.CantAttackOrBlockUnlessEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantedPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;

import java.util.List;

@CardRegistration(set = "JOU", collectorNumber = "39")
public class GodhunterOctopus extends Card {

    public GodhunterOctopus() {
        addStaticEffect(CantAttackOrBlockUnlessEffect.attack(
                new AnyOf(List.of(
                        Conditions.defendingPlayer(new ControlsPermanent(new PermanentIsEnchantmentPredicate())),
                        Conditions.defendingPlayer(new ControlsPermanent(new PermanentIsEnchantedPredicate()))
                )),
                "defending player controls an enchantment or an enchanted permanent"
        ));
    }
}
