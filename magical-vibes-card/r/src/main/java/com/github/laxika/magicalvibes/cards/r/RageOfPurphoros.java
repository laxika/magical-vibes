package com.github.laxika.magicalvibes.cards.r;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CantBeRegeneratedEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.ScryEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "THS", collectorNumber = "137")
public class RageOfPurphoros extends Card {

    public RageOfPurphoros() {
        target(TargetFilters.creature())
                .addSpellEffect(DealDamageEffect.toTargetCreature(4))
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(
                        new CantBeRegeneratedEffect(), Subjects.target()).asHarmful())
                .addSpellEffect(new ScryEffect(1));
    }
}
