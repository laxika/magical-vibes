package com.github.laxika.magicalvibes.cards.k;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CantBeRegeneratedEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.RegeneratesIfWouldBeDestroyedEffect;

import java.util.List;

@CardRegistration(set = "TSP", collectorNumber = "26")
@CardRegistration(set = "TSR", collectorNumber = "23")
public class KnightOfTheHolyNimbus extends Card {

    public KnightOfTheHolyNimbus() {
        addStaticEffect(new RegeneratesIfWouldBeDestroyedEffect());

        addActivatedAbility(new ActivatedAbility(false, "{2}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(new CantBeRegeneratedEffect(), Subjects.source())),
                "{2}: This creature can't be regenerated this turn. Only your opponents may activate this ability.")
                .withActivatableByAnyPlayer()
                .withActivatableOnlyByOpponents());
    }
}
