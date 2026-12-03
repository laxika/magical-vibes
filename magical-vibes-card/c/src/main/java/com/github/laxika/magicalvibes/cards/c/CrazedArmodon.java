package com.github.laxika.magicalvibes.cards.c;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.ActivatedAbility;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.Keyword;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.effect.DestroyTargetPermanentEffect;
import com.github.laxika.magicalvibes.model.effect.GrantKeywordEffect;
import com.github.laxika.magicalvibes.model.effect.RegisterDelayedStepTriggerEffect;
import com.github.laxika.magicalvibes.model.effect.Subjects;
import com.github.laxika.magicalvibes.model.trigger.ActivePlayer;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

@CardRegistration(set = "TMP", collectorNumber = "220")
public class CrazedArmodon extends Card {

    public CrazedArmodon() {
        // {G}: This creature gets +3/+0 and gains trample until end of turn. Destroy this creature
        // at the beginning of the next end step. Activate only once each turn.
        addActivatedAbility(new ActivatedAbility(
                false, "{G}",
                List.of(
                        BoostEffect.self(3, 0),
                        new GrantKeywordEffect(Keyword.TRAMPLE, Subjects.source()),
                        RegisterDelayedStepTriggerEffect.aboutSourceAtNext(Triggers.endStep(ActivePlayer.ANY),
                                new DestroyTargetPermanentEffect(Subjects.triggering()))
                ),
                "{G}: This creature gets +3/+0 and gains trample until end of turn. Destroy this "
                        + "creature at the beginning of the next end step. Activate only once each turn.",
                1));
    }
}
