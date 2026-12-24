package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.effect.ChooseDamageSourceEffect;
import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ProtectionFromColorsEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfCost;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "ODY", collectorNumber = "40")
public class PilgrimOfJustice extends Card {

    public PilgrimOfJustice() {
        addStaticEffect(new ProtectionFromColorsEffect(Set.of(CardColor.RED)));

        addActivatedAbility(new ActivatedAbility(
                false,
                "{W}",
                List.of(
                        new SacrificeSelfCost(),
                        new SequenceEffect(ChooseDamageSourceEffect.matching(new PermanentColorInPredicate(Set.of(CardColor.RED)), "red")
                                .andPrevent(PreventDamageEffect.toEveryone().onlyNextTime()))
                ),
                "{W}, Sacrifice this creature: The next time a red source of your choice would deal damage this turn, prevent that damage."
        ));
    }
}
