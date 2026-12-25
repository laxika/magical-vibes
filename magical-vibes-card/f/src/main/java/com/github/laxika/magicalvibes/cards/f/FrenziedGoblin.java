package com.github.laxika.magicalvibes.cards.f;

import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.CantBlockEffect;
import com.github.laxika.magicalvibes.model.effect.UnlessPaysEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentIsCreaturePredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPredicateTargetFilter;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

@CardRegistration(set = "M15", collectorNumber = "142")
@CardRegistration(set = "A25", collectorNumber = "131")
@CardRegistration(set = "FDN", collectorNumber = "199")
@CardRegistration(set = "RAV", collectorNumber = "125")
@CardRegistration(set = "DDN", collectorNumber = "2")
@CardRegistration(set = "GK1", collectorNumber = "81")
public class FrenziedGoblin extends Card {

    public FrenziedGoblin() {
        // Whenever this creature attacks, you may pay {R}. If you do, target creature can't block this turn.
        // The target is chosen as the trigger goes on the stack; the payment choice happens at resolution.
        target(new PermanentPredicateTargetFilter(
                new PermanentIsCreaturePredicate(),
                "Target creature"
        )).addTrigger(Triggers.attacks(), UnlessPaysEffect.youMayPay("{R}", ApplyRuleToPermanentEffect.untilEndOfTurn(
                new CantBlockEffect(), Subjects.target()))
                .withPrompt("Pay {R} so target creature can't block this turn?"));
    }
}
