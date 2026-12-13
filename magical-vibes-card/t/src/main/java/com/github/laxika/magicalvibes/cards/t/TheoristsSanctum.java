package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.condition.ControlsPermanent;
import com.github.laxika.magicalvibes.model.effect.EmpowerJaceEffect;
import com.github.laxika.magicalvibes.model.effect.RevealSubtypeOrEntersTappedEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasAnySubtypePredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "FRA", collectorNumber = "191")
public class TheoristsSanctum extends Card {

    public TheoristsSanctum() {
        // As this land enters, you may behold a Jace. If you don't, this land enters tapped.
        // Beholding chooses a Jace you control or reveals a Jace card from your hand: the reveal is offered,
        // and controlling a Jace lets the land enter untapped.
        addStaticEffect(new RevealSubtypeOrEntersTappedEffect(
                CardSubtype.JACE,
                new ControlsPermanent(new PermanentHasAnySubtypePredicate(Set.of(CardSubtype.JACE)))));

        // ({T}: Add {U}.)
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.BLUE));

        // {2}{U}, {T}: Empower Jace 2.
        addActivatedAbility(new ActivatedAbility(true, "{2}{U}", List.of(new EmpowerJaceEffect(2)),
                "{2}{U}, {T}: Empower Jace 2."));
    }
}
