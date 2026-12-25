package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.SpellCastTimingRestriction;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantStaticEffectToPlayerEffect;
import com.github.laxika.magicalvibes.model.effect.MustAttackEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedEndStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentAttackedThisTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledByActivePlayerPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentControlledContinuouslySinceBeginningOfTurnPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentNotPredicate;

import java.util.List;

@CardRegistration(set = "4ED", collectorNumber = "101")
@CardRegistration(set = "SUM", collectorNumber = "80")
@CardRegistration(set = "3ED", collectorNumber = "80")
@CardRegistration(set = "2ED", collectorNumber = "78")
@CardRegistration(set = "LEA", collectorNumber = "77")
@CardRegistration(set = "LEB", collectorNumber = "78")
public class SirensCall extends Card {

    public SirensCall() {
        setSpellCastTimingRestriction(SpellCastTimingRestriction.OPPONENTS_TURN_BEFORE_ATTACKERS);

        // The requirement modifies the rules, so it also binds creatures the active player gains later this turn
        // (CR 611.2c).
        addSpellEffect(GrantStaticEffectToPlayerEffect.untilEndOfTurn(new MustAttackEffect(Subjects.allCreatures(),
                        new PermanentControlledByActivePlayerPredicate())));
        addSpellEffect(RegisterDelayedEndStepTriggerEffect.aboutActivePlayer(DestroyTargetPermanentEffect.allTargetPlayerControls(
                new PermanentAllOfPredicate(List.of(
                        new PermanentIsCreaturePredicate(),
                        new PermanentNotPredicate(new PermanentHasSubtypePredicate(CardSubtype.WALL)),
                        new PermanentNotPredicate(new PermanentAttackedThisTurnPredicate()),
                        new PermanentControlledContinuouslySinceBeginningOfTurnPredicate())))));
    }
}
