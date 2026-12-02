package com.github.laxika.magicalvibes.cards.g;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.SpellCastTimingRestriction;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.DrawCardEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "ALL", collectorNumber = "73a")
@CardRegistration(set = "ALL", collectorNumber = "73b")
@CardRegistration(set = "ME4", collectorNumber = "124")
public class GorillaWarCry extends Card {

    public GorillaWarCry() {
        // Cast this spell only during combat before blockers are declared.
        setSpellCastTimingRestriction(SpellCastTimingRestriction.COMBAT_BEFORE_BLOCKERS);

        // All creatures gain menace until end of turn.
        addSpellEffect(new GrantKeywordEffect(Keyword.MENACE, Subjects.allCreatures()));

        // Draw a card at the beginning of the next turn's upkeep.
        addSpellEffect(RegisterDelayedStepTriggerEffect.atNextTurnsUpkeep(new DrawCardEffect(1)));
    }
}
