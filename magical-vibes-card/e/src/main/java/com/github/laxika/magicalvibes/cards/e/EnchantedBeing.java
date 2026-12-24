package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.PreventDamageToRecipientsEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsEnchantedPredicate;
import java.util.List;

@CardRegistration(set = "LEG", collectorNumber = "12")
public class EnchantedBeing extends Card {

    public EnchantedBeing() {
        addStaticEffect(PreventDamageToRecipientsEffect.to(Subjects.source()).from(new PermanentAllOfPredicate(List.of(
                new PermanentIsCreaturePredicate(), new PermanentIsEnchantedPredicate()))).combatOnly());
    }
}
