package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.SpellCastTimingRestriction;
import com.github.laxika.magicalvibes.model.effect.CantAttackEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "DRK", collectorNumber = "8")
public class Festival extends Card {

    public Festival() {
        setSpellCastTimingRestriction(SpellCastTimingRestriction.OPPONENTS_UPKEEP);
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new CantAttackEffect(Subjects.allCreatures())));
    }
}
