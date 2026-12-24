package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.TapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;

import java.util.List;

@CardRegistration(set = "LEG", collectorNumber = "146")
public class Feint extends Card {

    public Feint() {
        // Tap all creatures blocking target attacking creature. Prevent all combat damage that would be dealt this
        // turn by that creature and each creature blocking it.
        target(new PermanentPredicateTargetFilter(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentIsAttackingPredicate()
                )),
                "Target must be an attacking creature."
        ))
                .addSpellEffect(new TapPermanentsEffect(
                        Subjects.blockersOf(Subjects.target(), new PermanentIsCreaturePredicate())))
                .addSpellEffect(PreventDamageEffect.allCombatByTargetCreatures())
                .addSpellEffect(PreventDamageEffect.dealtBy(
                        Subjects.blockersOf(Subjects.target(), new PermanentIsCreaturePredicate())).combatOnly());
    }
}
