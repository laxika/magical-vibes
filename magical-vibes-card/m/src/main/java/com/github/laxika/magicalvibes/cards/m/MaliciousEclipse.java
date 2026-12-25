package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.ExileCreaturesInsteadOfDyingEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;

@CardRegistration(set = "LCI", collectorNumber = "111")
public class MaliciousEclipse extends Card {

    public MaliciousEclipse() {
        // All creatures get -2/-2 until end of turn.
        addSpellEffect(BoostEffect.allCreatures(-2, -2));

        // If a creature an opponent controls would die this turn, exile it instead.
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(
                new ExileCreaturesInsteadOfDyingEffect(Subjects.eachOpponent())));
    }
}
