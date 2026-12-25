package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.SpellCastTimingRestriction;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

@CardRegistration(set = "5ED", collectorNumber = "260")
@CardRegistration(set = "ICE", collectorNumber = "212")
@CardRegistration(set = "ME2", collectorNumber = "145")
public class Panic extends Card {

    public Panic() {
        // Cast this spell only during combat before blockers are declared.
        setSpellCastTimingRestriction(SpellCastTimingRestriction.COMBAT_BEFORE_BLOCKERS);

        // Target creature can't block this turn.
        target(TargetFilters.creature()).addSpellEffect(ApplyRuleToPermanentEffect.untilEndOfTurn(
                new CantBlockEffect(), Subjects.target()));

        // Draw a card at the beginning of the next turn's upkeep.
        addSpellEffect(RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(1)));
    }
}
