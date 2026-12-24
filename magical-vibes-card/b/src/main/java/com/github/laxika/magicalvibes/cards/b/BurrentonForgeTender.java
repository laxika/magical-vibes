package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "LRW", collectorNumber = "7")
@CardRegistration(set = "MD1", collectorNumber = "22")
@CardRegistration(set = "IMA", collectorNumber = "14")
public class BurrentonForgeTender extends Card {

    public BurrentonForgeTender() {
        addStaticEffect(new ProtectionFromColorsEffect(Set.of(CardColor.RED)));

        addActivatedAbility(new ActivatedAbility(
                false,
                null,
                List.of(
                        new SacrificeSelfCost(),
                        new SequenceEffect(ChooseDamageSourceEffect.matching(new PermanentColorInPredicate(Set.of(CardColor.RED)), "red")
                        .andPrevent(PreventDamageEffect.toEveryone()))
                ),
                "Sacrifice this creature: Prevent all damage a red source of your choice would deal this turn."
        ));
    }
}
