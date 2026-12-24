package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantedPredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "LEG", collectorNumber = "127")
public class WallOfPutridFlesh extends Card {

    public WallOfPutridFlesh() {
        addStaticEffect(new ProtectionFromColorsEffect(Set.of(CardColor.WHITE)));
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.source()).from(new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(), new PermanentIsEnchantedPredicate()))));
    }
}
