package com.github.laxika.magicalvibes.cards.v;

import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.effect.CanBeBlockedOnlyByFilterEffect;
import com.github.laxika.magicalvibes.model.effect.ApplyRuleToPermanentEffect;
import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.CardSubtype;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.filter.PermanentHasSubtypePredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "ALL", collectorNumber = "82a")
@CardRegistration(set = "ALL", collectorNumber = "82b")
@CardRegistration(set = "ME2", collectorNumber = "152")
public class VarchildsCrusader extends Card {

    public VarchildsCrusader() {
        // {0}: This creature can't be blocked this turn except by Walls.
        // Sacrifice this creature at the beginning of the next end step.
        addActivatedAbility(new ActivatedAbility(false, "{0}",
                List.of(
                        ApplyRuleToPermanentEffect.untilEndOfTurn(new CanBeBlockedOnlyByFilterEffect(
                                new PermanentHasSubtypePredicate(CardSubtype.WALL), "Walls"), Subjects.source()),
                        RegisterDelayedStepTriggerEffect.aboutSourceAtNext(Triggers.endStep(ActivePlayer.ANY),
                                SacrificeSelfEffect.ofTriggeringPermanent())),
                "{0}: This creature can't be blocked this turn except by Walls. Sacrifice this creature at the beginning of the next end step."));
    }
}
