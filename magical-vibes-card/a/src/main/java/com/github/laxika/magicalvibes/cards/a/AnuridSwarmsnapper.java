package com.github.laxika.magicalvibes.cards.a;

import com.github.laxika.magicalvibes.model.effect.GrantAdditionalBlockEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "JUD", collectorNumber = "105")
public class AnuridSwarmsnapper extends Card {

    public AnuridSwarmsnapper() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{1}{G}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(
                        new GrantAdditionalBlockEffect(1), Subjects.source())),
                "{1}{G}: This creature can block an additional creature this turn."
        ));
    }
}
