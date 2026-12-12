package com.github.laxika.magicalvibes.cards.s;

import com.github.laxika.magicalvibes.cards.CardRegistration;
import com.github.laxika.magicalvibes.cards.p.PeerReview;
import com.github.laxika.magicalvibes.model.Card;
import com.github.laxika.magicalvibes.model.trigger.ObjectRelation;
import com.github.laxika.magicalvibes.model.effect.BecomePreparedEffect;
import com.github.laxika.magicalvibes.model.effect.SurveilEffect;
import com.github.laxika.magicalvibes.model.trigger.Triggers;

/** Semester Foreseer // Peer Review (FRA 39). */
@CardRegistration(set = "FRA", collectorNumber = "39")
public class SemesterForeseerPeerReview extends Card {

    public SemesterForeseerPeerReview() {
        setBackFaceCard(new PeerReview());
        // This creature enters prepared.
        addStaticEffect(new BecomePreparedEffect());
        // When this creature enters, surveil 1.
        addTrigger(Triggers.enters(ObjectRelation.THIS), new SurveilEffect(1));
    }

    @Override
    public String getBackFaceClassName() {
        return "PeerReview";
    }
}
