package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardType;
import com.github.laxika.magicalvibes.model.ManaAbilities;
import com.github.laxika.magicalvibes.model.ManaColor;
import com.github.laxika.magicalvibes.model.effect.CopyExceptions;
import com.github.laxika.magicalvibes.model.effect.CopyPermanentOnEnterEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;


@CardRegistration(set = "BRC", collectorNumber = "16")
@CardRegistration(set = "BRC", collectorNumber = "63")
public class MachineGodsEffigy extends Card {

    public MachineGodsEffigy() {
        addStaticEffect(CopyPermanentOnEnterEffect.of(new PermanentIsCreaturePredicate(), "creature")
                .except(CopyExceptions.onlyA(CardType.ARTIFACT)
                        .alsoWithAbilities(ManaAbilities.tapFor(ManaColor.BLUE))));
        addActivatedAbility(ManaAbilities.tapFor(ManaColor.BLUE));
    }
}
