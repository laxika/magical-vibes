package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;

import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.MustBeBlockedByAllCreaturesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import java.util.List;

@CardRegistration(set = "RAV", collectorNumber = "96")
public class Mortipede extends Card {

    public Mortipede() {
        addActivatedAbility(new ActivatedAbility(
                false,
                "{2}{G}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustBeBlockedByAllCreaturesEffect(),
                        Subjects.source())),
                "{2}{G}: All creatures able to block this creature this turn do so."
        ));
    }
}
