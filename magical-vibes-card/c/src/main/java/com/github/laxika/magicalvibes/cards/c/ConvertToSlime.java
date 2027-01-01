package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.amount.AmountThisWay;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.condition.Conditions;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;


@CardRegistration(set = "DSC", collectorNumber = "37")
@CardRegistration(set = "DSC", collectorNumber = "64")
public class ConvertToSlime extends Card {

    public ConvertToSlime() {
        setAllowSharedTargets(true);
        target(TargetFilters.artifact(), 0, 1);
        target(TargetFilters.creature(), 0, 1);
        target(TargetFilters.enchantment(), 0, 1);
        addSpellEffect(DestroyTargetPermanentEffect.eachTarget());
        addSpellEffect(new ConditionalEffect(
                        Conditions.delirium(),
                        CreateTokenEffect.creature("Ooze", AmountThisWay.destroyedManaValue(), CardColor.GREEN,
                                CardSubtype.OOZE)));
    }
}
