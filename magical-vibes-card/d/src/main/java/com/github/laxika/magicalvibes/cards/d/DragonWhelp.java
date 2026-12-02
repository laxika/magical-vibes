package com.github.laxika.magicalvibes.cards.d;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.condition.ActivationCount;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.ConditionalEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.SacrificeSelfEffect;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "M10", collectorNumber = "133")
@CardRegistration(set = "LEB", collectorNumber = "142")
@CardRegistration(set = "2ED", collectorNumber = "142")
@CardRegistration(set = "DRB", collectorNumber = "4")
@CardRegistration(set = "4ED", collectorNumber = "186")
@CardRegistration(set = "3ED", collectorNumber = "143")
@CardRegistration(set = "SUM", collectorNumber = "143")
@CardRegistration(set = "TSB", collectorNumber = "59")
@CardRegistration(set = "DDG", collectorNumber = "54")
@CardRegistration(set = "DMU", collectorNumber = "120")
@CardRegistration(set = "DMR", collectorNumber = "116")
@CardRegistration(set = "CMD", collectorNumber = "120")
@CardRegistration(set = "CMA", collectorNumber = "81")
@CardRegistration(set = "LEA", collectorNumber = "141")
@CardRegistration(set = "ARC", collectorNumber = "35")
public class DragonWhelp extends Card {

    public DragonWhelp() {
        addActivatedAbility(new ActivatedAbility(false, "{R}", List.of(
                BoostEffect.self(1, 0),
                new ConditionalEffect(new ActivationCount(4, 0),
                        RegisterDelayedStepTriggerEffect.aboutSourceAtNext(Triggers.endStep(ActivePlayer.ANY),
                                SacrificeSelfEffect.ofTriggeringPermanent()))),
                "{R}: Dragon Whelp gets +1/+0 until end of turn. If this ability has been activated four or more times this turn, sacrifice Dragon Whelp at the beginning of the next end step."));
    }
}
