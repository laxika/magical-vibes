package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.RedirectDamageEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "PCY", collectorNumber = "17")
public class MirrorStrike extends Card {

    public MirrorStrike() {
        target(TargetFilters.unblockedAttackingCreature())
                .addSpellEffect(RedirectDamageEffect.toItsController().dealtTo(Subjects.you())
                        .by(Subjects.target()).combatOnly());
    }
}
