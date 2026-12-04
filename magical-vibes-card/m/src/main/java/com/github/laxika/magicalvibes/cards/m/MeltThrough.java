package com.github.laxika.magicalvibes.cards.m;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.StaticAbility;
import com.github.laxika.magicalvibes.model.condition.TargetPermanentMatches;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.DamageNotRemovedDuringCleanupEffect;
import com.github.laxika.magicalvibes.model.effect.DealDamageEffect;
import com.github.laxika.magicalvibes.model.effect.PerpetuallyGrantAbilitiesEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;

import java.util.List;

@CardRegistration(set = "YBRO", collectorNumber = "10")
public class MeltThrough extends Card {

    public MeltThrough() {
        addSpellEffect(DealDamageEffect.toAnyTarget(2));
        addSpellEffect(new ConditionalEffect(new TargetPermanentMatches(new PermanentIsCreaturePredicate()),
                new PerpetuallyGrantAbilitiesEffect(Subjects.cardsOf(Subjects.targetDeclaredElsewhere()),
                        List.of(StaticAbility.of(new DamageNotRemovedDuringCleanupEffect())))));
    }
}
