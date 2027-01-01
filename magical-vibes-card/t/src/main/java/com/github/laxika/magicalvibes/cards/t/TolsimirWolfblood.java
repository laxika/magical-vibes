package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.StaticBoostEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentColorInPredicate;

import java.util.List;
import java.util.Set;

@CardRegistration(set = "RAV", collectorNumber = "236")
@CardRegistration(set = "GK1", collectorNumber = "121")
@CardRegistration(set = "RVR", collectorNumber = "234")
public class TolsimirWolfblood extends Card {

    public TolsimirWolfblood() {
        // Other green creatures you control get +1/+1.
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.otherCreaturesYouControl(),
                new PermanentColorInPredicate(Set.of(CardColor.GREEN))));

        // Other white creatures you control get +1/+1.
        addStaticEffect(new StaticBoostEffect(1, 1, Subjects.otherCreaturesYouControl(),
                new PermanentColorInPredicate(Set.of(CardColor.WHITE))));

        // {T}: Create Voja, a legendary 2/2 green and white Wolf creature token.
        addActivatedAbility(new ActivatedAbility(
                true, null,
                List.of(CreateTokenEffect.creature("Voja", 2, 2, List.of(CardColor.GREEN, CardColor.WHITE),
                        CardSubtype.WOLF)
                        .legendary()),
                "{T}: Create Voja, a legendary 2/2 green and white Wolf creature token."));
    }
}
