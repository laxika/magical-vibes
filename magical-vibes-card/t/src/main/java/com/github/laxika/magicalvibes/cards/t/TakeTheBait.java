package com.github.laxika.magicalvibes.cards.t;

import com.github.laxika.magicalvibes.model.effect.PreventDamageEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentIsPlaneswalkerPredicate;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.SpellCastTimingRestriction;
import com.github.laxika.magicalvibes.model.effect.AdditionalCombatPhaseEffect;
import com.github.laxika.magicalvibes.model.effect.GoadTargetCreatureUntilNextTurnEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.UntapPermanentsEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsAttackingPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import java.util.List;

@CardRegistration(set = "MKC", collectorNumber = "43")
@CardRegistration(set = "MKC", collectorNumber = "353")
public class TakeTheBait extends Card {

    public TakeTheBait() {
        setSpellCastTimingRestriction(SpellCastTimingRestriction.OPPONENTS_COMBAT);
        addSpellEffect(PreventDamageEffect.toYouAnd(Subjects.controlledBy(Subjects.you(), new PermanentIsPlaneswalkerPredicate())).combatOnly());
        addSpellEffect(new UntapPermanentsEffect(Subjects.controlledBy(Subjects.eachPlayer(),
                new PermanentAllOfPredicate(List.of(new PermanentIsCreaturePredicate(),
                        new PermanentIsAttackingPredicate())))));
        addSpellEffect(GoadTargetCreatureUntilNextTurnEffect.eachCreature(new PermanentIsAttackingPredicate()));
        addSpellEffect(new AdditionalCombatPhaseEffect(1));
    }
}
