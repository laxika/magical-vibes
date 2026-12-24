package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.FlipUntilLoseEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsBlockingPredicate;

@CardRegistration(set = "EXO", collectorNumber = "82")
public class FightingChance extends Card {

    public FightingChance() {
        addSpellEffect(FlipUntilLoseEffect.forEach(
                Subjects.controlledBy(Subjects.eachPlayer(), new PermanentIsBlockingPredicate())));
        addSpellEffect(PreventDamageEffect.dealtBy(Subjects.flippedFor(true)).combatOnly());
    }
}
