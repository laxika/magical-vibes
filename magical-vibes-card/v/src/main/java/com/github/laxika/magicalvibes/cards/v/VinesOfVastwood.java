package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.Kicked;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.KickerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TargetingRestrictionEffect;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "ZEN", collectorNumber = "193")
@CardRegistration(set = "MM2", collectorNumber = "168")
public class VinesOfVastwood extends Card {

    public VinesOfVastwood() {
        addStaticEffect(new KickerEffect("{G}"));

        target(TargetFilters.creature())
                .addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(
                        TargetingRestrictionEffect.opponentSpellsAndAbilities(), Subjects.target()))
                .addSpellEffect(new ConditionalEffect(
                        new Kicked(), BoostEffect.target(4, 4)));
    }
}
