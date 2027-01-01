package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardColor;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.CreateTokenEffect;
import com.github.laxika.magicalvibes.model.effect.GrantActivatedAbilityEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "OHOP", collectorNumber = "34")
@CardRegistration(set = "OPCA", collectorNumber = "70")
public class Shiv extends Card {

    public Shiv() {
        addStaticEffect(new GrantActivatedAbilityEffect(
                new ActivatedAbility(
                        false,
                        "{R}",
                        List.of(BoostEffect.self(1, 0)),
                        "{R}: This creature gets +1/+0 until end of turn."
                ),
                Subjects.otherCreatures()
        ));
        addTrigger(Triggers.chaosEnsues(), CreateTokenEffect.creature("Dragon", 5, 5, CardColor.RED, CardSubtype.DRAGON)
                .withKeywords(Keyword.FLYING));
    }
}
