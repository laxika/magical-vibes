package com.github.laxika.magicalvibes.cards.w;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterNextDrawReplacementEffect;
import com.github.laxika.magicalvibes.model.effect.ReturnToHandEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

import java.util.List;

@CardRegistration(set = "ONS", collectorNumber = "122")
public class WordsOfWind extends Card {

    public WordsOfWind() {
        addActivatedAbility(new ActivatedAbility(false, "{1}",
                List.of(RegisterNextDrawReplacementEffect.of(
                        ChoosePermanentsEffect.eachChoosesOne(Subjects.eachPlayer(),
                                Subjects.controlledBy(Subjects.eachPlayer()), "a permanent"),
                        new ReturnToHandEffect(Subjects.thisWay(StepKind.CHOOSE)))),
                "{1}: The next time you would draw a card this turn, each player returns a permanent they control to its owner's hand instead."));
    }
}
