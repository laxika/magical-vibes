package com.github.laxika.magicalvibes.cards.e;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CantBeRegeneratedEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.FlashbackCast;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "ODY", collectorNumber = "191")
public class EngulfingFlames extends Card {

    public EngulfingFlames() {
        target(TargetFilters.creature())
                .addSpellEffect(DealDamageEffect.toTargetCreature(1))
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(
                        new CantBeRegeneratedEffect(), Subjects.target()).asHarmful());
        addCastingOption(new FlashbackCast("{3}{R}"));
    }
}
