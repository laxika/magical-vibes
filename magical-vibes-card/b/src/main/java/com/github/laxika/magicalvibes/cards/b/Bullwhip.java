package com.github.laxika.magicalvibes.cards.b;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.TargetFilters;

import java.util.List;

@CardRegistration(set = "STH", collectorNumber = "132")
public class Bullwhip extends Card {

    public Bullwhip() {
        addActivatedAbility(new ActivatedAbility(
                true,
                "{2}",
                List.of(
                        DealDamageEffect.toTargetCreature(1),
                        ApplyRuleToPermanentEffect.untilEndOfTurn(new MustAttackEffect(), Subjects.target())),
                "{2}, {T}: This artifact deals 1 damage to target creature. That creature attacks this turn if able.",
                TargetFilters.creature()
        ));
    }
}
