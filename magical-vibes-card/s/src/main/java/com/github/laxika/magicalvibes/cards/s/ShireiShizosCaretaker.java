package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.SourceIsOnBattlefield;
import com.github.laxika.magicalvibes.model.effect.MayEffect;
import com.github.laxika.magicalvibes.model.effect.PutCardsOntoBattlefieldEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.filter.PermanentAllOfPredicate;
import com.github.laxika.magicalvibes.model.filter.PermanentPowerAtMostPredicate;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "BOK", collectorNumber = "81")
@CardRegistration(set = "UMA", collectorNumber = "112")
@CardRegistration(set = "CMM", collectorNumber = "186")
@CardRegistration(set = "CMM", collectorNumber = "676")
public class ShireiShizosCaretaker extends Card {

    public ShireiShizosCaretaker() {
        // "Whenever a creature with power 1 or less is put into your graveyard from the battlefield,
        // you may return that card to the battlefield at the beginning of the next end step if
        // Shirei is still on the battlefield."
        // The power check reads the dying permanent's last-known power, so a creature shrunk to 1 or
        // less before it died qualifies. The delayed return is gated on this exact Shirei permanent
        // still being on the battlefield at the end step.
        addTrigger(Triggers.dies(
                        new PermanentAllOfPredicate(List.of(Triggers.CREATURE, new PermanentPowerAtMostPredicate(1))),
                        ObjectRelation.YOU_OWN),
                RegisterDelayedStepTriggerEffect.aboutCardAtNext(
                        Triggers.endStep(ActivePlayer.ANY), Subjects.triggeringCards(),
                        new MayEffect(
                                new PutCardsOntoBattlefieldEffect(Subjects.triggeringCards()).underControlOf(Subjects.you()),
                                "Return that card to the battlefield?"))
                        .onlyIf(new SourceIsOnBattlefield()));
    }
}
