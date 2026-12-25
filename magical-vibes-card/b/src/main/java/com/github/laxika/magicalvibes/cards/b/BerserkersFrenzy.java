package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.SpellCastTimingRestriction;
import com.github.laxika.magicalvibes.model.StepKind;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.ChooseBlockersThisCombatEffect;
import com.github.laxika.magicalvibes.model.effect.ChoosePermanentsEffect;
import com.github.laxika.magicalvibes.model.effect.MustBlockEachCombatEffect;
import com.github.laxika.magicalvibes.model.effect.RollD20Effect;
import com.github.laxika.magicalvibes.model.effect.SequenceEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;

@CardRegistration(set = "AFC", collectorNumber = "29")
public class BerserkersFrenzy extends Card {

    public BerserkersFrenzy() {
        setSpellCastTimingRestriction(SpellCastTimingRestriction.BEFORE_BLOCKERS_DECLARED);
        addSpellEffect(RollD20Effect.keepingHighest(2,
                SequenceEffect.of(
                        ChoosePermanentsEffect.anyNumber(Subjects.allCreatures(), "any number of creatures"),
                        ApplyRuleToPermanentEffect.untilEndOfTurn(new MustBlockEachCombatEffect(),
                                Subjects.thisWay(StepKind.CHOOSE))),
                new ChooseBlockersThisCombatEffect(true),
                14));
    }
}
