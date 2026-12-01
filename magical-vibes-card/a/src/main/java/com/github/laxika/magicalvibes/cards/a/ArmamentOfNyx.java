package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.filter.PermanentIsHostOfSourceAuraPredicate;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.EnchantedPermanentConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantmentPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "JOU", collectorNumber = "4")
public class ArmamentOfNyx extends Card {

    public ArmamentOfNyx() {
        target(TargetFilters.creature())
                .addStaticEffect(new EnchantedPermanentConditionalEffect(
                        new PermanentIsEnchantmentPredicate(),
                        new GrantKeywordEffect(Keyword.DOUBLE_STRIKE, Subjects.attachedCreature()),
                        null))
                .addStaticEffect(PreventDamageToRecipientsEffect.dealtBy(new PermanentAllOfPredicate(List.of(
                        new PermanentIsHostOfSourceAuraPredicate(),
                        new PermanentNotPredicate(new PermanentIsEnchantmentPredicate())))));
    }
}
