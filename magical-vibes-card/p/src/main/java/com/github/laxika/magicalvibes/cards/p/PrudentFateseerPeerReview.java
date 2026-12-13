package com.github.laxika.magicalvibes.cards.p;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;
import com.github.laxika.magicalvibes.model.effect.BoostEffect;
import com.github.laxika.magicalvibes.model.trigger.TriggerLimit;
import com.github.laxika.magicalvibes.model.trigger.TriggerOptions;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

import java.util.List;

/** Prudent Fateseer // Peer Review (FRA 146). */
@CardRegistration(set = "FRA", collectorNumber = "146")
public class PrudentFateseerPeerReview extends Card {

    public PrudentFateseerPeerReview() {
        setBackFaceCard(new PeerReview());
        // This creature enters prepared.
        addStaticEffect(new BecomePreparedEffect());
        // Whenever you scry or surveil, creatures you control get +1/+0 until end of turn.
        // This ability triggers only once each turn.
        addTrigger(List.of(Triggers.youScry(), Triggers.youSurveil()),
                TriggerOptions.DEFAULT.withLimit(TriggerLimit.ONCE_EACH_TURN),
                BoostEffect.creaturesYouControl(1, 0));
    }

    @Override
    public String getBackFaceClassName() {
        return "PeerReview";
    }
}
