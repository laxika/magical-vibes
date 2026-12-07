package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.amount.Fixed;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PermanentSubject;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;

@CardRegistration(set = "BOK", collectorNumber = "94")
public class AuraBarbs extends Card {

    public AuraBarbs() {
        PermanentSubject enchantments = Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsEnchantmentPredicate());
        PermanentSubject auras = Subjects.controlledBy(Subjects.eachPlayer(), new PermanentHasSubtypePredicate(CardSubtype.AURA));
        addSpellEffect(DealDamageEffect.to(Subjects.controllerOf(enchantments), 2).dealtBy(enchantments));
        addSpellEffect(DealDamageEffect.eachToAttachedCreature(auras, new Fixed(2)));
    }
}
