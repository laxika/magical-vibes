package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CantBeRegeneratedEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;

import java.util.List;

@CardRegistration(set = "EXO", collectorNumber = "84")
@CardRegistration(set = "TPR", collectorNumber = "135")
public class FurnaceBrood extends Card {

    public FurnaceBrood() {
        addActivatedAbility(new ActivatedAbility(false, "{R}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(
                        new CantBeRegeneratedEffect(), Subjects.target()).asHarmful()),
                "{R}: Target creature can't be regenerated this turn."));
    }
}
