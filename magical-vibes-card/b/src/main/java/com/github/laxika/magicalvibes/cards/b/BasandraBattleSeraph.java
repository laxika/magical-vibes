package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.OpponentsCantCastOrActivateDuringYourTurnEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "VMA", collectorNumber = "244")
@CardRegistration(set = "CMD", collectorNumber = "184")
@CardRegistration(set = "CMA", collectorNumber = "174")
public class BasandraBattleSeraph extends Card {

    public BasandraBattleSeraph() {
        // Players can't cast spells during combat.
        addStaticEffect(OpponentsCantCastOrActivateDuringYourTurnEffect.duringCombat(Subjects.eachPlayer()));

        // {R}: Target creature attacks this turn if able.
        addActivatedAbility(new ActivatedAbility(
                false,
                "{R}",
                List.of(ApplyRuleToPermanentEffect.untilEndOfTurn(new MustAttackEffect(), Subjects.target())),
                "{R}: Target creature attacks this turn if able.",
                TargetFilters.creature()
        ));
    }
}
