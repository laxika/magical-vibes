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

@CardRegistration(set = "ODY", collectorNumber = "41")
public class PilgrimOfVirtue extends Card {

    public PilgrimOfVirtue() {
        addStaticEffect(new ProtectionFromColorsEffect(Set.of(CardColor.BLACK)));
        addActivatedAbility(new ActivatedAbility(
                false,
                "{W}",
                List.of(
                        new SacrificeSelfCost(),
                        new SequenceEffect(ChooseDamageSourceEffect.matching(new PermanentColorInPredicate(Set.of(CardColor.BLACK)), "black")
                                .andPrevent(PreventDamageEffect.toEveryone().onlyNextTime()))),
                "{W}, Sacrifice this creature: The next time a black source of your choice would deal damage this turn, prevent that damage."
        ));
    }
}
